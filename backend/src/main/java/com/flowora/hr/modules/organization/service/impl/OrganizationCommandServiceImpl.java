package com.flowora.hr.modules.organization.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;
import com.flowora.hr.modules.organization.dto.MergeDepartmentPreviewRequest;
import com.flowora.hr.modules.organization.dto.MergeDepartmentRequest;
import com.flowora.hr.modules.organization.dto.MergeEmployeePositionMapping;
import com.flowora.hr.modules.organization.dto.NodeOrderItem;
import com.flowora.hr.modules.organization.dto.UpdateNodeOrderRequest;
import com.flowora.hr.modules.organization.entity.Department;
import com.flowora.hr.modules.organization.entity.OrganizationNode;
import com.flowora.hr.modules.organization.entity.OrganizationNodeRelation;
import com.flowora.hr.modules.organization.entity.Position;
import com.flowora.hr.modules.organization.enums.OrganizationNodeStatus;
import com.flowora.hr.modules.organization.enums.OrganizationNodeType;
import com.flowora.hr.modules.organization.enums.PositionSequence;
import com.flowora.hr.modules.organization.integration.CurrentOperatorProvider;
import com.flowora.hr.modules.organization.integration.EmployeeOrganizationGateway;
import com.flowora.hr.modules.organization.integration.EmployeeSummary;
import com.flowora.hr.modules.organization.mapper.DepartmentMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeRelationMapper;
import com.flowora.hr.modules.organization.mapper.PositionMapper;
import com.flowora.hr.modules.organization.service.OrganizationCommandService;
import com.flowora.hr.modules.organization.service.OrganizationOutboxService;
import com.flowora.hr.modules.organization.service.OrganizationVersionService;
import com.flowora.hr.modules.organization.vo.MergePreviewVO;
import com.flowora.hr.modules.organization.vo.MergeResultVO;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrganizationCommandServiceImpl implements OrganizationCommandService {
    private static final int MAX_LEVEL = 5;
    private final DepartmentMapper departmentMapper;
    private final OrganizationNodeMapper nodeMapper;
    private final OrganizationNodeRelationMapper relationMapper;
    private final PositionMapper positionMapper;
    private final OrganizationVersionService versionService;
    private final OrganizationOutboxService outboxService;
    private final EmployeeOrganizationGateway employeeGateway;
    private final CurrentOperatorProvider operatorProvider;
    private final RedissonClient redissonClient;
    private final TransactionTemplate transactionTemplate;

    @Override
    public void updateOrder(Long parentNodeId, UpdateNodeOrderRequest request) {
        RLock lock = redissonClient.getLock("lock:org:order:" + parentNodeId);
        withLock(lock, () -> transactionTemplate.executeWithoutResult(status -> {
            versionService.lockAndVerify(request.version());
            OrganizationNode parent = nodeMapper.selectById(parentNodeId);
            if (parent == null || !OrganizationNodeType.DEPARTMENT.name().equals(parent.getNodeType())) {
                throw new BusinessException(OrganizationErrorCode.EMPLOYEE_NODE_NOT_PARENT, "员工节点不能包含下级节点");
            }
            OrganizationNodeRelation parentRelation = relationMapper.selectCurrentForUpdate(parentNodeId);
            if (parentRelation == null) {
                throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "父部门缺少当前组织关系");
            }
            Set<Long> requested = request.nodes().stream().map(NodeOrderItem::nodeId).collect(Collectors.toSet());
            if (requested.size() != request.nodes().size()) {
                throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "排序节点不能重复");
            }
            List<OrganizationNodeRelation> relations = relationMapper.selectCurrentChildrenForUpdate(parentNodeId).stream()
                    .filter(relation -> requested.contains(relation.getChildNodeId())).toList();
            if (relations.size() != requested.size()) {
                throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "排序节点不属于同一父部门");
            }
            Map<Long, Integer> orders = request.nodes().stream()
                    .collect(Collectors.toMap(NodeOrderItem::nodeId, NodeOrderItem::sortOrder));
            long operatorId = operatorProvider.operatorId();
            LocalDateTime now = LocalDateTime.now();
            for (OrganizationNodeRelation relation : relations) {
                int sortOrder = orders.get(relation.getChildNodeId());
                closeAndReplace(relation, parentNodeId, parentRelation, relation.getDepartmentLevel(), now,
                        operatorId, sortOrder);
                OrganizationNode child = nodeMapper.selectById(relation.getChildNodeId());
                if (child != null && OrganizationNodeType.DEPARTMENT.name().equals(child.getNodeType())) {
                    Department department = departmentMapper.selectById(child.getBusinessId());
                    department.setSortOrder(sortOrder);
                    department.setUpdaterId(operatorId);
                    if (departmentMapper.updateById(department) != 1) throw versionConflict();
                }
            }
            long revision = versionService.incrementLocked(operatorId);
            outboxService.recordChange("ORGANIZATION_ORDER_CHANGED", versionService.encode(revision), now,
                    Set.of(parent.getBusinessId()), Set.of(), "org-order-" + parentNodeId + "-" + revision, operatorId);
        }));
    }

    @Override
    @Transactional(readOnly = true)
    public MergePreviewVO previewMerge(MergeDepartmentPreviewRequest request) {
        MergeContext context = validateMerge(request.sourceId(), request.targetId());
        return new MergePreviewVO(new MergePreviewVO.DepartmentSummary(context.source().getId(), context.source().getName()),
                new MergePreviewVO.DepartmentSummary(context.target().getId(), context.target().getName()),
                context.employeeIds().size(), context.childDepartmentRelations().size(), List.of(),
                context.employeeIds().stream().map(employeeId -> {
                    EmployeeSummary summary = context.employeeSummaries().get(employeeId);
                    return new MergePreviewVO.AffectedEmployee(summary.employeeId(), summary.employeeNo(), summary.name(),
                            summary.positionId(), summary.positionName(), summary.jobLevel());
                }).toList());
    }

    @Override
    public MergeResultVO merge(MergeDepartmentRequest request) {
        RLock lock = redissonClient.getLock("lock:org:department-merge");
        final MergeResultVO[] result = new MergeResultVO[1];
        withLock(lock, () -> transactionTemplate.executeWithoutResult(status -> {
            long operatorId = operatorProvider.operatorId();
            LocalDateTime now = LocalDateTime.now();
            long revision = versionService.lockAndIncrement(operatorId);
            String requestId = "dept-merge-" + request.sourceId() + "-" + request.targetId() + "-" + revision;
            MergeContext context = validateMerge(request.sourceId(), request.targetId(), true);
            Map<Long, Long> positionMappings = validatePositionMappings(request.employeePositionMappings(), context);

            int migrated = employeeGateway.reassignDepartmentForMerge(context.source().getId(), context.target().getId(),
                    positionMappings, now, requestId);
            if (migrated != context.employeeIds().size()) {
                throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT,
                        "员工档案实际更新人数与组织关系迁移人数不一致");
            }
            migrateDirectEmployees(context, now, operatorId);
            migrateChildDepartments(context, now, operatorId);

            OrganizationNodeRelation sourceRelation = relationMapper.selectCurrentForUpdate(context.sourceNode().getId());
            sourceRelation.setCurrentFlag(0);
            sourceRelation.setEffectiveEndTime(now);
            sourceRelation.setUpdaterId(operatorId);
            if (relationMapper.updateById(sourceRelation) != 1) throw versionConflict();
            context.sourceNode().setStatus(OrganizationNodeStatus.INACTIVE.name());
            context.sourceNode().setUpdaterId(operatorId);
            if (nodeMapper.updateById(context.sourceNode()) != 1) throw versionConflict();
            if (nodeMapper.deleteById(context.sourceNode().getId()) != 1) throw versionConflict();
            context.source().setUpdaterId(operatorId);
            if (departmentMapper.updateById(context.source()) != 1) throw versionConflict();
            if (departmentMapper.deleteById(context.source().getId()) != 1) throw versionConflict();

            Set<Long> affectedDepartments = new LinkedHashSet<>();
            affectedDepartments.add(context.source().getId());
            affectedDepartments.add(context.target().getId());
            affectedDepartments.addAll(context.childDepartmentRelations().stream()
                    .map(relation -> context.nodes().get(relation.getChildNodeId()).getBusinessId()).toList());
            outboxService.recordChange("DEPARTMENT_MERGED", versionService.encode(revision), now,
                    affectedDepartments, context.employeeIds(), requestId, operatorId);
            result[0] = new MergeResultVO(migrated, context.source().getName(), context.target().getName());
        }));
        return result[0];
    }

    private MergeContext validateMerge(Long sourceId, Long targetId) {
        return validateMerge(sourceId, targetId, false);
    }

    private MergeContext validateMerge(Long sourceId, Long targetId, boolean forUpdate) {
        if (Objects.equals(sourceId, targetId)) {
            throw new BusinessException(OrganizationErrorCode.MERGE_SAME_DEPARTMENT, "不能将部门合并到自身");
        }
        Department source = requireDepartment(sourceId);
        Department target = requireDepartment(targetId);
        OrganizationNode sourceNode = requireDepartmentNode(sourceId);
        OrganizationNode targetNode = requireDepartmentNode(targetId);
        OrganizationNodeRelation sourceRelation = forUpdate
                ? relationMapper.selectCurrentForUpdate(sourceNode.getId()) : requireCurrentRelation(sourceNode.getId());
        OrganizationNodeRelation targetRelation = forUpdate
                ? relationMapper.selectCurrentForUpdate(targetNode.getId()) : requireCurrentRelation(targetNode.getId());
        if (sourceRelation == null || targetRelation == null) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "部门缺少当前组织关系");
        }
        if (targetRelation.getNodePath().startsWith(sourceRelation.getNodePath())) {
            throw new BusinessException(OrganizationErrorCode.MERGE_TO_DESCENDANT, "不能将父部门合并到子部门");
        }

        List<OrganizationNodeRelation> direct = forUpdate
                ? relationMapper.selectCurrentChildrenForUpdate(sourceNode.getId())
                : relationMapper.selectList(new LambdaQueryWrapper<OrganizationNodeRelation>()
                .eq(OrganizationNodeRelation::getParentNodeId, sourceNode.getId())
                .eq(OrganizationNodeRelation::getCurrentFlag, 1));
        Map<Long, OrganizationNode> nodes = direct.isEmpty() ? Map.of()
                : nodeMapper.selectBatchIds(direct.stream().map(OrganizationNodeRelation::getChildNodeId).toList()).stream()
                .collect(Collectors.toMap(OrganizationNode::getId, Function.identity()));
        List<OrganizationNodeRelation> childDepartments = direct.stream()
                .filter(relation -> OrganizationNodeType.DEPARTMENT.name().equals(nodes.get(relation.getChildNodeId()).getNodeType()))
                .toList();
        List<Long> employeeIds = direct.stream()
                .filter(relation -> OrganizationNodeType.EMPLOYEE.name().equals(nodes.get(relation.getChildNodeId()).getNodeType()))
                .map(relation -> nodes.get(relation.getChildNodeId()).getBusinessId()).toList();
        Map<Long, EmployeeSummary> summaries = employeeGateway.batchSummaries(employeeIds, LocalDateTime.now());
        if (summaries.size() != employeeIds.size()
                || summaries.values().stream().anyMatch(summary -> !summary.activeForOrganization())) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT,
                    "员工档案与当前组织关系不一致");
        }

        int delta = target.getLevel() - source.getLevel();
        for (OrganizationNodeRelation child : childDepartments) {
            List<OrganizationNodeRelation> subtree = relationMapper.selectCurrentSubtree(child.getNodePath());
            int maxLevel = subtree.stream().map(OrganizationNodeRelation::getDepartmentLevel).filter(Objects::nonNull)
                    .max(Integer::compareTo).orElse(child.getDepartmentLevel());
            if (maxLevel + delta > MAX_LEVEL) {
                throw new BusinessException(OrganizationErrorCode.MERGE_LEVEL_EXCEEDED, "合并后部门层级超过5级");
            }
        }
        return new MergeContext(source, target, sourceNode, targetNode, sourceRelation, targetRelation,
                direct, childDepartments, employeeIds, summaries, nodes);
    }

    private Map<Long, Long> validatePositionMappings(List<MergeEmployeePositionMapping> mappings,
                                                     MergeContext context) {
        List<MergeEmployeePositionMapping> requested = mappings == null ? List.of() : mappings;
        Map<Long, Long> byEmployee = requested.stream().collect(Collectors.toMap(
                MergeEmployeePositionMapping::employeeId, MergeEmployeePositionMapping::targetPositionId,
                (first, duplicate) -> {
                    throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT,
                            "同一员工只能选择一个目标职位");
                }, java.util.LinkedHashMap::new));
        if (!byEmployee.keySet().equals(new LinkedHashSet<>(context.employeeIds()))) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT,
                    "请为每位合并员工选择目标部门职位");
        }
        Map<Long, Position> targetPositions = new java.util.HashMap<>();
        for (Long positionId : new LinkedHashSet<>(byEmployee.values())) {
            Position position = positionMapper.selectById(positionId);
            if (position == null || !Objects.equals(position.getDepartmentId(), context.target().getId())) {
                throw new BusinessException(OrganizationErrorCode.POSITION_NOT_FOUND,
                        "目标职位不存在或不属于目标部门");
            }
            targetPositions.put(positionId, position);
        }
        for (Map.Entry<Long, Long> mapping : byEmployee.entrySet()) {
            EmployeeSummary employee = context.employeeSummaries().get(mapping.getKey());
            Position targetPosition = targetPositions.get(mapping.getValue());
            if (employee == null || !PositionSequence.parse(targetPosition.getSequence())
                    .containsLevel(targetPosition.getLevelRange(), employee.jobLevel())) {
                throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT,
                        "员工职级与目标职位职级范围不兼容");
            }
        }
        return byEmployee;
    }

    private void migrateDirectEmployees(MergeContext context, LocalDateTime now, long operatorId) {
        Set<Long> childDepartmentRelationIds = context.childDepartmentRelations().stream()
                .map(OrganizationNodeRelation::getId).collect(Collectors.toSet());
        for (OrganizationNodeRelation relation : context.directRelations()) {
            if (childDepartmentRelationIds.contains(relation.getId())) continue;
            closeAndReplace(relation, context.targetNode().getId(), context.targetRelation(), null, now, operatorId);
        }
    }

    private void migrateChildDepartments(MergeContext context, LocalDateTime now, long operatorId) {
        int delta = context.target().getLevel() - context.source().getLevel();
        for (OrganizationNodeRelation child : context.childDepartmentRelations()) {
            String oldNodePath = child.getNodePath();
            String newNodePath = context.targetRelation().getNodePath() + child.getChildNodeId() + "/";
            List<OrganizationNodeRelation> subtree = relationMapper.selectCurrentSubtree(oldNodePath);
            closeAndReplace(child, context.targetNode().getId(), context.targetRelation(),
                    child.getDepartmentLevel() + delta, now, operatorId);
            for (OrganizationNodeRelation descendant : subtree) {
                if (Objects.equals(descendant.getId(), child.getId())) continue;
                String descendantPath = newNodePath + descendant.getNodePath().substring(oldNodePath.length());
                Integer departmentLevel = descendant.getDepartmentLevel() == null ? null
                        : descendant.getDepartmentLevel() + delta;
                replacePreservingParent(descendant, descendantPath, descendant.getNodeLevel() + delta,
                        departmentLevel, now, operatorId);
            }
            OrganizationNode childNode = context.nodes().get(child.getChildNodeId());
            Department childDepartment = departmentMapper.selectById(childNode.getBusinessId());
            String oldDeptPath = childDepartment.getDeptPath();
            String newDeptPath = context.target().getDeptPath() + childDepartment.getId() + "/";
            List<Department> departments = departmentMapper.selectList(new LambdaQueryWrapper<Department>()
                    .likeRight(Department::getDeptPath, oldDeptPath));
            for (Department department : departments) {
                department.setDeptPath(newDeptPath + department.getDeptPath().substring(oldDeptPath.length()));
                department.setLevel(department.getLevel() + delta);
                if (Objects.equals(department.getId(), childDepartment.getId())) {
                    department.setParentId(context.target().getId());
                }
                department.setUpdaterId(operatorId);
                if (departmentMapper.updateById(department) != 1) throw versionConflict();
            }
        }
    }

    private void closeAndReplace(OrganizationNodeRelation relation, Long parentNodeId,
                                 OrganizationNodeRelation parentRelation, Integer departmentLevel,
                                 LocalDateTime now, long operatorId) {
        closeAndReplace(relation, parentNodeId, parentRelation, departmentLevel, now, operatorId,
                relation.getSortOrder());
    }

    private void closeAndReplace(OrganizationNodeRelation relation, Long parentNodeId,
                                 OrganizationNodeRelation parentRelation, Integer departmentLevel,
                                 LocalDateTime now, long operatorId, int sortOrder) {
        String path = parentRelation.getNodePath() + relation.getChildNodeId() + "/";
        replaceRelation(relation, parentNodeId, path, parentRelation.getNodeLevel() + 1,
                departmentLevel, sortOrder, now, operatorId);
    }

    private void replacePreservingParent(OrganizationNodeRelation relation, String nodePath, int nodeLevel,
                                         Integer departmentLevel, LocalDateTime now, long operatorId) {
        replaceRelation(relation, relation.getParentNodeId(), nodePath, nodeLevel, departmentLevel,
                relation.getSortOrder(), now, operatorId);
    }

    private void replaceRelation(OrganizationNodeRelation relation, Long parentNodeId, String nodePath,
                                 int nodeLevel, Integer departmentLevel, int sortOrder,
                                 LocalDateTime now, long operatorId) {
        int nextVersion = relation.getVersion() + 1;
        relation.setCurrentFlag(0);
        relation.setEffectiveEndTime(now);
        relation.setUpdaterId(operatorId);
        if (relationMapper.updateById(relation) != 1) throw versionConflict();
        OrganizationNodeRelation replacement = new OrganizationNodeRelation();
        replacement.setId(IdWorker.getId());
        replacement.setParentNodeId(parentNodeId);
        replacement.setChildNodeId(relation.getChildNodeId());
        replacement.setRelationType("PRIMARY");
        replacement.setSortOrder(sortOrder);
        replacement.setNodeLevel(nodeLevel);
        replacement.setDepartmentLevel(departmentLevel);
        replacement.setNodePath(nodePath);
        replacement.setEffectiveStartTime(now);
        replacement.setCurrentFlag(1);
        replacement.setVersion(nextVersion);
        replacement.setCreatorId(operatorId);
        replacement.setUpdaterId(operatorId);
        relationMapper.insert(replacement);
    }

    private Department requireDepartment(Long id) {
        Department department = departmentMapper.selectById(id);
        if (department == null) throw new BusinessException(OrganizationErrorCode.DEPARTMENT_NOT_FOUND, "部门不存在");
        return department;
    }

    private OrganizationNode requireDepartmentNode(Long id) {
        OrganizationNode node = nodeMapper.selectOne(new LambdaQueryWrapper<OrganizationNode>()
                .eq(OrganizationNode::getNodeType, OrganizationNodeType.DEPARTMENT.name())
                .eq(OrganizationNode::getBusinessId, id));
        if (node == null) throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "部门缺少组织节点");
        return node;
    }

    private OrganizationNodeRelation requireCurrentRelation(Long nodeId) {
        OrganizationNodeRelation relation = relationMapper.selectOne(new LambdaQueryWrapper<OrganizationNodeRelation>()
                .eq(OrganizationNodeRelation::getChildNodeId, nodeId)
                .eq(OrganizationNodeRelation::getCurrentFlag, 1));
        if (relation == null) throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "部门缺少当前组织关系");
        return relation;
    }

    private void withLock(RLock lock, Runnable action) {
        boolean acquired = false;
        try {
            acquired = lock.tryLock(0, 30, TimeUnit.SECONDS);
            if (!acquired) throw new BusinessException(OrganizationErrorCode.ORGANIZATION_VERSION_CONFLICT, "组织架构正在被其他操作修改");
            action.run();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_VERSION_CONFLICT, "获取组织架构锁被中断");
        } finally {
            if (acquired && lock.isHeldByCurrentThread()) lock.unlock();
        }
    }

    private BusinessException versionConflict() {
        return new BusinessException(OrganizationErrorCode.ORGANIZATION_VERSION_CONFLICT, "组织关系已变更，请刷新后重试");
    }

    private record MergeContext(Department source, Department target, OrganizationNode sourceNode,
                                OrganizationNode targetNode, OrganizationNodeRelation sourceRelation,
                                OrganizationNodeRelation targetRelation,
                                List<OrganizationNodeRelation> directRelations,
                                List<OrganizationNodeRelation> childDepartmentRelations,
                                List<Long> employeeIds, Map<Long, EmployeeSummary> employeeSummaries,
                                Map<Long, OrganizationNode> nodes) {
    }
}
