package com.flowora.hr.modules.organization.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;
import com.flowora.hr.modules.organization.dto.CreateDepartmentRequest;
import com.flowora.hr.modules.organization.dto.MoveDepartmentRequest;
import com.flowora.hr.modules.organization.dto.UpdateDepartmentRequest;
import com.flowora.hr.modules.organization.entity.Department;
import com.flowora.hr.modules.organization.entity.OrganizationNode;
import com.flowora.hr.modules.organization.entity.OrganizationNodeRelation;
import com.flowora.hr.modules.organization.enums.OrganizationNodeStatus;
import com.flowora.hr.modules.organization.enums.OrganizationNodeType;
import com.flowora.hr.modules.organization.integration.CurrentOperatorProvider;
import com.flowora.hr.modules.organization.integration.EmployeeOrganizationGateway;
import com.flowora.hr.modules.organization.integration.EmployeeSummary;
import com.flowora.hr.modules.organization.integration.DepartmentEmployeeMember;
import com.flowora.hr.modules.organization.integration.OrganizationDataScopeGateway;
import com.flowora.hr.modules.organization.integration.ResolvedDataScope;
import com.flowora.hr.modules.organization.mapper.DepartmentMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeRelationMapper;
import com.flowora.hr.modules.organization.service.DepartmentService;
import com.flowora.hr.modules.organization.service.OrganizationCacheService;
import com.flowora.hr.modules.organization.service.OrganizationOutboxService;
import com.flowora.hr.modules.organization.service.OrganizationVersionService;
import com.flowora.hr.modules.organization.vo.DepartmentVO;
import com.flowora.hr.modules.organization.vo.DepartmentManagerCandidateVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.Collection;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DepartmentServiceImpl implements DepartmentService {
    private static final int MAX_LEVEL = 5;
    private final DepartmentMapper departmentMapper;
    private final OrganizationNodeMapper nodeMapper;
    private final OrganizationNodeRelationMapper relationMapper;
    private final OrganizationVersionService versionService;
    private final OrganizationOutboxService outboxService;
    private final EmployeeOrganizationGateway employeeGateway;
    private final OrganizationDataScopeGateway dataScopeGateway;
    private final OrganizationCacheService cacheService;
    private final CurrentOperatorProvider operatorProvider;

    @Override
    @Transactional
    public DepartmentVO create(CreateDepartmentRequest request) {
        long operatorId = operatorProvider.operatorId();
        long revision = versionService.lockAndIncrement(operatorId);
        if (request.managerId() != null) {
            throw new BusinessException(OrganizationErrorCode.DEPARTMENT_MANAGER_INVALID,
                    "New departments must be staffed before a manager is assigned");
        }
        Department parent = request.parentId() == null ? null : requireDepartment(request.parentId(), true);
        if (parent != null && parent.getLevel() >= MAX_LEVEL) {
            throw new BusinessException(OrganizationErrorCode.DEPARTMENT_LEVEL_EXCEEDED, "部门层级不能超过5级");
        }

        long departmentId = IdWorker.getId();
        String code = generatedCode(departmentId);
        ensureCodeUnique(code);
        Department department = new Department();
        department.setId(departmentId);
        department.setName(request.name().trim());
        department.setCode(code);
        department.setParentId(parent == null ? null : parent.getId());
        department.setLevel(parent == null ? 1 : parent.getLevel() + 1);
        department.setDeptPath((parent == null ? "/" : parent.getDeptPath()) + departmentId + "/");
        department.setManagerId(null);
        department.setSortOrder(request.sortOrder());
        department.setDescription(request.description());
        department.setIsDeleted(0);
        department.setCreatorId(operatorId);
        department.setUpdaterId(operatorId);
        try {
            departmentMapper.insert(department);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(OrganizationErrorCode.DEPARTMENT_CODE_EXISTS, "部门编码已存在");
        }

        OrganizationNode node = new OrganizationNode();
        node.setId(IdWorker.getId());
        node.setNodeType(OrganizationNodeType.DEPARTMENT.name());
        node.setBusinessId(departmentId);
        node.setStatus(OrganizationNodeStatus.ACTIVE.name());
        node.setVersion(0);
        node.setIsDeleted(0);
        node.setCreatorId(operatorId);
        node.setUpdaterId(operatorId);
        nodeMapper.insert(node);

        OrganizationNode parentNode = parent == null ? null : requireDepartmentNode(parent.getId());
        OrganizationNodeRelation parentRelation = parentNode == null ? null : requireCurrentRelation(parentNode.getId());
        OrganizationNodeRelation relation = newRelation(node.getId(), parentNode == null ? null : parentNode.getId(),
                parentRelation, request.sortOrder(), department.getLevel(), operatorId, LocalDateTime.now());
        relationMapper.insert(relation);

        String version = versionService.encode(revision);
        outboxService.recordChange("DEPARTMENT_CREATED", version, LocalDateTime.now(),
                Set.of(departmentId), Set.of(), "dept-create-" + departmentId, operatorId);
        return toVO(department, parent, null, 0);
    }

    @Override
    @Transactional
    public void update(Long id, UpdateDepartmentRequest request) {
        long operatorId = operatorProvider.operatorId();
        long revision = versionService.lockAndIncrement(operatorId);
        Department department = requireDepartment(id, false);
        if (request.managerId() != null) {
            throw new BusinessException(OrganizationErrorCode.DEPARTMENT_MANAGER_INVALID,
                    "Use the department manager endpoint to change a manager");
        }
        if (request.name() != null) department.setName(request.name().trim());
        if (request.sortOrder() != null) department.setSortOrder(request.sortOrder());
        if (request.description() != null) department.setDescription(request.description());
        LocalDateTime now = LocalDateTime.now();
        department.setUpdaterId(operatorId);
        ensureUpdated(departmentMapper.updateById(department));

        if (request.sortOrder() != null) {
            OrganizationNode node = requireDepartmentNode(id);
            OrganizationNodeRelation relation = relationMapper.selectCurrentForUpdate(node.getId());
            if (relation == null) {
                throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT,
                        "部门缺少当前组织关系");
            }
            replaceRelation(relation, relation.getParentNodeId(), relation.getNodePath(), relation.getNodeLevel(),
                    relation.getDepartmentLevel(), request.sortOrder(), now, operatorId);
        }
        outboxService.recordChange("DEPARTMENT_UPDATED", versionService.encode(revision), now,
                Set.of(id), Set.of(), "dept-update-" + id + "-" + revision, operatorId);
    }

    @Override
    @Transactional
    public void move(Long id, MoveDepartmentRequest request) {
        long operatorId = operatorProvider.operatorId();
        versionService.lockAndVerify(request.version());
        Department department = requireDepartment(id, false);
        Department target = request.targetParentDepartmentId() == null
                ? null : requireDepartment(request.targetParentDepartmentId(), true);
        if (target != null && Objects.equals(id, target.getId())) {
            throw moveCycle();
        }

        OrganizationNode node = requireDepartmentNode(id);
        OrganizationNode targetNode = target == null ? null : requireDepartmentNode(target.getId());
        OrganizationNodeRelation current = relationMapper.selectCurrentForUpdate(node.getId());
        OrganizationNodeRelation targetRelation = targetNode == null ? null
                : relationMapper.selectCurrentForUpdate(targetNode.getId());
        if (current == null || (targetNode != null && targetRelation == null)) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT,
                    "部门缺少当前组织关系");
        }
        if (targetRelation != null && targetRelation.getNodePath().startsWith(current.getNodePath())) {
            throw moveCycle();
        }

        List<OrganizationNodeRelation> subtree = relationMapper.selectCurrentSubtree(current.getNodePath());
        int newDepartmentLevel = target == null ? 1 : target.getLevel() + 1;
        int delta = newDepartmentLevel - department.getLevel();
        int maxLevel = subtree.stream().map(OrganizationNodeRelation::getDepartmentLevel)
                .filter(Objects::nonNull).max(Integer::compareTo).orElse(department.getLevel());
        if (maxLevel + delta > MAX_LEVEL) {
            throw new BusinessException(OrganizationErrorCode.DEPARTMENT_LEVEL_EXCEEDED, "部门层级不能超过5级");
        }

        LocalDateTime now = LocalDateTime.now();
        String oldNodePath = current.getNodePath();
        String newNodePath = (targetRelation == null ? "/" : targetRelation.getNodePath()) + node.getId() + "/";
        int replacementVersion = current.getVersion() + 1;
        current.setCurrentFlag(0);
        current.setEffectiveEndTime(now);
        current.setUpdaterId(operatorId);
        ensureUpdated(relationMapper.updateById(current));

        OrganizationNodeRelation replacement = newRelation(node.getId(), targetNode == null ? null : targetNode.getId(),
                targetRelation, request.sortOrder(), newDepartmentLevel, operatorId, now);
        replacement.setVersion(replacementVersion);
        relationMapper.insert(replacement);

        for (OrganizationNodeRelation descendant : subtree) {
            if (Objects.equals(descendant.getId(), current.getId())) continue;
            String descendantPath = newNodePath + descendant.getNodePath().substring(oldNodePath.length());
            Integer departmentLevel = descendant.getDepartmentLevel() == null ? null
                    : descendant.getDepartmentLevel() + delta;
            replaceRelation(descendant, descendant.getParentNodeId(), descendantPath,
                    descendant.getNodeLevel() + delta, departmentLevel, descendant.getSortOrder(), now, operatorId);
        }

        String oldDeptPath = department.getDeptPath();
        String newDeptPath = (target == null ? "/" : target.getDeptPath()) + id + "/";
        List<Long> affectedDepartmentIds = synchronizeDepartmentCompatibility(
                subtree, id, oldDeptPath, newDeptPath, delta, operatorId);
        department.setParentId(target == null ? null : target.getId());
        department.setDeptPath(newDeptPath);
        department.setLevel(newDepartmentLevel);
        department.setSortOrder(request.sortOrder());
        department.setUpdaterId(operatorId);
        ensureUpdated(departmentMapper.updateById(department));

        long revision = versionService.incrementLocked(operatorId);
        outboxService.recordChange("DEPARTMENT_MOVED", versionService.encode(revision), now,
                affectedDepartmentIds, Set.of(), "dept-move-" + id + "-" + revision, operatorId);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        long operatorId = operatorProvider.operatorId();
        long revision = versionService.lockAndIncrement(operatorId);
        Department department = requireDepartment(id, false);
        OrganizationNode node = requireDepartmentNode(id);
        List<OrganizationNodeRelation> children = relationMapper.selectCurrentChildrenForUpdate(node.getId());
        if (!children.isEmpty()) {
            Map<Long, OrganizationNode> childNodes = nodeMapper.selectBatchIds(children.stream()
                            .map(OrganizationNodeRelation::getChildNodeId).toList()).stream()
                    .collect(Collectors.toMap(OrganizationNode::getId, Function.identity()));
            boolean hasEmployee = children.stream().map(OrganizationNodeRelation::getChildNodeId)
                    .map(childNodes::get).filter(Objects::nonNull)
                    .anyMatch(child -> OrganizationNodeType.EMPLOYEE.name().equals(child.getNodeType()));
            if (hasEmployee) {
                throw new BusinessException(OrganizationErrorCode.DEPARTMENT_HAS_EMPLOYEES, "该部门下存在在职员工，无法删除");
            }
            throw new BusinessException(OrganizationErrorCode.DEPARTMENT_HAS_CHILDREN, "请先删除子部门");
        }

        LocalDateTime now = LocalDateTime.now();
        OrganizationNodeRelation relation = requireCurrentRelation(node.getId());
        relation.setCurrentFlag(0);
        relation.setEffectiveEndTime(now);
        relation.setUpdaterId(operatorId);
        ensureUpdated(relationMapper.updateById(relation));
        node.setStatus(OrganizationNodeStatus.INACTIVE.name());
        node.setUpdaterId(operatorId);
        ensureUpdated(nodeMapper.updateById(node));
        ensureUpdated(nodeMapper.deleteById(node.getId()));
        department.setUpdaterId(operatorId);
        ensureUpdated(departmentMapper.updateById(department));
        ensureUpdated(departmentMapper.deleteById(id));
        outboxService.recordChange("DEPARTMENT_DELETED", versionService.encode(revision), now,
                Set.of(id), Set.of(), "dept-delete-" + id + "-" + revision, operatorId);
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentVO get(Long id) {
        ResolvedDataScope scope = dataScopeGateway.resolve("org:dept:view");
        if (!scope.all() && !scope.departmentIds().contains(id)) {
            throw new BusinessException(202002, "无权访问该部门范围");
        }
        String cacheKey = "dept:info:" + id + ":" + versionService.currentVersion();
        var cached = cacheService.get(cacheKey, DepartmentVO.class);
        if (cached.isPresent()) return cached.get();
        Department department = requireDepartment(id, false);
        Department parent = department.getParentId() == null ? null : departmentMapper.selectById(department.getParentId());
        EmployeeSummary manager = managerSummary(department.getManagerId());
        long count = countEmployeesInSubtree(department);
        DepartmentVO result = toVO(department, parent, manager, count);
        cacheService.put(cacheKey, result, Duration.ofHours(1));
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentManagerCandidateVO> managerCandidates(Long id) {
        Department department = requireDepartment(id, false);
        Set<Long> assignedElsewhere = departmentMapper.selectList(new LambdaQueryWrapper<Department>()
                        .isNotNull(Department::getManagerId))
                .stream().filter(item -> !Objects.equals(item.getId(), id)).map(Department::getManagerId)
                .collect(Collectors.toSet());
        List<DepartmentManagerCandidateVO> candidates = employeeGateway.activeDepartmentMembers(id, LocalDateTime.now()).stream()
                .filter(member -> !assignedElsewhere.contains(member.employeeId())
                        || Objects.equals(member.employeeId(), department.getManagerId()))
                .sorted(Comparator.comparing(DepartmentEmployeeMember::name)
                        .thenComparing(DepartmentEmployeeMember::employeeId))
                .map(member -> new DepartmentManagerCandidateVO(member.employeeId(), member.employeeNo(), member.name(),
                        member.positionId(), member.positionName(), member.jobLevel()))
                .collect(Collectors.toCollection(ArrayList::new));
        if (department.getManagerId() != null && candidates.stream().noneMatch(candidate ->
                Objects.equals(candidate.employeeId(), department.getManagerId()))) {
            EmployeeSummary current = employeeGateway.batchSummaries(List.of(department.getManagerId()), LocalDateTime.now())
                    .get(department.getManagerId());
            if (current != null) candidates.add(new DepartmentManagerCandidateVO(current.employeeId(), current.employeeNo(),
                    current.name(), current.positionId(), current.positionName(), current.jobLevel()));
        }
        return candidates;
    }

    @Override
    @Transactional
    public void setManager(Long id, Long managerId) {
        long operatorId = operatorProvider.operatorId();
        long revision = versionService.lockAndIncrement(operatorId);
        Department department = requireDepartment(id, false);
        if (managerId != null && !Objects.equals(managerId, department.getManagerId())) {
            employeeGateway.validateActiveDepartmentMember(managerId, id, LocalDateTime.now());
            long otherDepartmentCount = departmentMapper.selectCount(new LambdaQueryWrapper<Department>()
                    .eq(Department::getManagerId, managerId).ne(Department::getId, id));
            if (otherDepartmentCount > 0) {
                throw new BusinessException(OrganizationErrorCode.DEPARTMENT_MANAGER_INVALID,
                        "The employee already manages another department");
            }
        }
        department.setManagerId(managerId);
        department.setUpdaterId(operatorId);
        ensureUpdated(departmentMapper.updateById(department));
        LocalDateTime now = LocalDateTime.now();
        outboxService.recordChange("DEPARTMENT_MANAGER_UPDATED", versionService.encode(revision), now,
                Set.of(id), Set.of(), "dept-manager-" + id + "-" + revision, operatorId);
    }

    private List<Long> synchronizeDepartmentCompatibility(List<OrganizationNodeRelation> subtree, Long rootDepartmentId,
                                                           String oldPath, String newPath,
                                                           int delta, long operatorId) {
        Map<Long, OrganizationNode> nodes = nodeMapper.selectBatchIds(subtree.stream()
                        .map(OrganizationNodeRelation::getChildNodeId).toList()).stream()
                .filter(node -> OrganizationNodeType.DEPARTMENT.name().equals(node.getNodeType()))
                .collect(Collectors.toMap(OrganizationNode::getId, Function.identity()));
        List<Long> departmentIds = nodes.values().stream().map(OrganizationNode::getBusinessId).toList();
        if (departmentIds.isEmpty()) return List.of(rootDepartmentId);
        for (Department item : departmentMapper.selectBatchIds(departmentIds)) {
            if (Objects.equals(item.getId(), rootDepartmentId)) continue;
            item.setDeptPath(newPath + item.getDeptPath().substring(oldPath.length()));
            item.setLevel(item.getLevel() + delta);
            item.setUpdaterId(operatorId);
            ensureUpdated(departmentMapper.updateById(item));
        }
        return departmentIds;
    }

    private long countEmployeesInSubtree(Department department) {
        OrganizationNode node = requireDepartmentNode(department.getId());
        OrganizationNodeRelation relation = requireCurrentRelation(node.getId());
        List<OrganizationNodeRelation> subtree = relationMapper.selectCurrentSubtree(relation.getNodePath());
        Map<Long, OrganizationNode> nodes = nodeMapper.selectBatchIds(subtree.stream()
                        .map(OrganizationNodeRelation::getChildNodeId).toList()).stream()
                .collect(Collectors.toMap(OrganizationNode::getId, Function.identity()));
        List<Long> employeeIds = nodes.values().stream()
                .filter(item -> OrganizationNodeType.EMPLOYEE.name().equals(item.getNodeType()))
                .map(OrganizationNode::getBusinessId).toList();
        return employeeGateway.batchSummaries(employeeIds, LocalDateTime.now()).values().stream()
                .filter(EmployeeSummary::activeForOrganization).count();
    }

    private EmployeeSummary managerSummary(Long managerId) {
        if (managerId == null) return null;
        return employeeGateway.batchSummaries(List.of(managerId), LocalDateTime.now()).get(managerId);
    }

    private DepartmentVO toVO(Department department, Department parent, EmployeeSummary manager, long employeeCount) {
        return new DepartmentVO(department.getId(), department.getName(), department.getCode(), department.getParentId(),
                parent == null ? null : parent.getName(), department.getDeptPath(), department.getLevel(),
                department.getManagerId(), manager == null ? null : manager.name(), department.getSortOrder(),
                department.getDescription(), employeeCount, department.getCreateTime(), department.getUpdateTime(),
                DepartmentVO.emptyChildren());
    }

    private OrganizationNodeRelation newRelation(Long childNodeId, Long parentNodeId,
                                                  OrganizationNodeRelation parentRelation, int sortOrder,
                                                  int departmentLevel, long operatorId, LocalDateTime now) {
        OrganizationNodeRelation relation = new OrganizationNodeRelation();
        relation.setId(IdWorker.getId());
        relation.setParentNodeId(parentNodeId);
        relation.setChildNodeId(childNodeId);
        relation.setRelationType("PRIMARY");
        relation.setSortOrder(sortOrder);
        relation.setNodeLevel(parentRelation == null ? 1 : parentRelation.getNodeLevel() + 1);
        relation.setDepartmentLevel(departmentLevel);
        relation.setNodePath((parentRelation == null ? "/" : parentRelation.getNodePath()) + childNodeId + "/");
        relation.setEffectiveStartTime(now);
        relation.setCurrentFlag(1);
        relation.setVersion(0);
        relation.setCreatorId(operatorId);
        relation.setUpdaterId(operatorId);
        return relation;
    }

    private void replaceRelation(OrganizationNodeRelation current, Long parentNodeId, String nodePath,
                                 int nodeLevel, Integer departmentLevel, int sortOrder,
                                 LocalDateTime effectiveTime, long operatorId) {
        int nextVersion = current.getVersion() + 1;
        current.setCurrentFlag(0);
        current.setEffectiveEndTime(effectiveTime);
        current.setUpdaterId(operatorId);
        ensureUpdated(relationMapper.updateById(current));
        OrganizationNodeRelation replacement = new OrganizationNodeRelation();
        replacement.setId(IdWorker.getId());
        replacement.setParentNodeId(parentNodeId);
        replacement.setChildNodeId(current.getChildNodeId());
        replacement.setRelationType(current.getRelationType());
        replacement.setSortOrder(sortOrder);
        replacement.setNodeLevel(nodeLevel);
        replacement.setDepartmentLevel(departmentLevel);
        replacement.setNodePath(nodePath);
        replacement.setEffectiveStartTime(effectiveTime);
        replacement.setCurrentFlag(1);
        replacement.setVersion(nextVersion);
        replacement.setCreatorId(operatorId);
        replacement.setUpdaterId(operatorId);
        relationMapper.insert(replacement);
    }

    private void ensureCodeUnique(String code) {
        Long count = departmentMapper.selectCount(new LambdaQueryWrapper<Department>()
                .eq(Department::getCode, code.trim().toUpperCase()));
        if (count > 0) {
            throw new BusinessException(OrganizationErrorCode.DEPARTMENT_CODE_EXISTS, "部门编码已存在");
        }
    }

    private String generatedCode(long departmentId) {
        long space = 78_364_164L;
        long candidate = Math.floorMod(departmentId, space);
        for (long offset = 0; offset < space; offset++) {
            String suffix = Long.toString((candidate + offset) % space, 36).toUpperCase(Locale.ROOT);
            String code = "D" + "0".repeat(7 - suffix.length()) + suffix;
            if (departmentMapper.selectCount(new LambdaQueryWrapper<Department>().eq(Department::getCode, code)) == 0) {
                return code;
            }
        }
        throw new BusinessException(OrganizationErrorCode.DEPARTMENT_CODE_EXISTS, "部门编码已耗尽");
    }

    private Department requireDepartment(Long id, boolean parentMessage) {
        Department department = departmentMapper.selectById(id);
        if (department == null) {
            int code = parentMessage ? OrganizationErrorCode.PARENT_DEPARTMENT_NOT_FOUND : OrganizationErrorCode.DEPARTMENT_NOT_FOUND;
            throw new BusinessException(code, parentMessage ? "上级部门不存在" : "部门不存在");
        }
        return department;
    }

    private OrganizationNode requireDepartmentNode(Long departmentId) {
        OrganizationNode node = nodeMapper.selectOne(new LambdaQueryWrapper<OrganizationNode>()
                .eq(OrganizationNode::getNodeType, OrganizationNodeType.DEPARTMENT.name())
                .eq(OrganizationNode::getBusinessId, departmentId));
        if (node == null) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "部门缺少组织节点");
        }
        return node;
    }

    private OrganizationNodeRelation requireCurrentRelation(Long nodeId) {
        OrganizationNodeRelation relation = relationMapper.selectOne(new LambdaQueryWrapper<OrganizationNodeRelation>()
                .eq(OrganizationNodeRelation::getChildNodeId, nodeId)
                .eq(OrganizationNodeRelation::getCurrentFlag, 1)
                .eq(OrganizationNodeRelation::getRelationType, "PRIMARY"));
        if (relation == null) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "组织节点缺少当前关系");
        }
        return relation;
    }

    private BusinessException moveCycle() {
        return new BusinessException(OrganizationErrorCode.DEPARTMENT_MOVE_CYCLE, "不能移动到自身或下级部门");
    }

    private void ensureUpdated(int rows) {
        if (rows != 1) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_VERSION_CONFLICT, "组织关系已变更，请刷新后重试");
        }
    }
}
