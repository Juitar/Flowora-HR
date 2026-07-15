package com.flowora.hr.modules.organization.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;
import com.flowora.hr.modules.organization.dto.EmployeeRelationChangeCommand;
import com.flowora.hr.modules.organization.entity.Department;
import com.flowora.hr.modules.organization.entity.OrganizationNode;
import com.flowora.hr.modules.organization.entity.OrganizationNodeRelation;
import com.flowora.hr.modules.organization.entity.Position;
import com.flowora.hr.modules.organization.enums.OrganizationNodeStatus;
import com.flowora.hr.modules.organization.enums.OrganizationNodeType;
import com.flowora.hr.modules.organization.enums.EmployeeRelationChangeType;
import com.flowora.hr.modules.organization.mapper.DepartmentMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeRelationMapper;
import com.flowora.hr.modules.organization.mapper.PositionMapper;
import com.flowora.hr.modules.organization.service.OrganizationEmployeeRelationApplicationService;
import com.flowora.hr.modules.organization.service.OrganizationOutboxService;
import com.flowora.hr.modules.organization.service.OrganizationVersionService;
import com.flowora.hr.modules.organization.vo.EmployeeRelationChangeResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class OrganizationEmployeeRelationApplicationServiceImpl implements OrganizationEmployeeRelationApplicationService {
    private final DepartmentMapper departmentMapper;
    private final PositionMapper positionMapper;
    private final OrganizationNodeMapper nodeMapper;
    private final OrganizationNodeRelationMapper relationMapper;
    private final OrganizationVersionService versionService;
    private final OrganizationOutboxService outboxService;

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public EmployeeRelationChangeResult applyChange(EmployeeRelationChangeCommand command) {
        long revision = versionService.lockAndIncrement(0L);
        requireExpectedVersion(command);
        OrganizationNode employeeNode = findEmployeeNode(command.employeeId());
        OrganizationNodeRelation current = employeeNode == null ? null : relationMapper.selectCurrentForUpdate(employeeNode.getId());
        if (command.expectedRelationVersion() != null
                && (current == null || !Objects.equals(command.expectedRelationVersion(), current.getVersion()))) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_VERSION_CONFLICT, "员工组织关系已变更，请刷新后重试");
        }

        Set<Long> affected = affectedDepartments(current);
        int relationVersion;
        if (command.changeType() == EmployeeRelationChangeType.REGULARIZATION
                || command.changeType() == EmployeeRelationChangeType.RESIGNATION_APPROVED) {
            requireExistingRelation(current, "转正员工缺少当前组织关系");
            relationVersion = current.getVersion();
        } else if (command.changeType() == EmployeeRelationChangeType.LEAVE) {
            requireExistingRelation(current, "离职员工缺少当前组织关系");
            relationVersion = closeCurrent(current, command);
            employeeNode.setStatus(OrganizationNodeStatus.INACTIVE.name());
            employeeNode.setUpdaterId(0L);
            if (nodeMapper.updateById(employeeNode) != 1) throw relationConflict();
        } else {
            validateEstablishCommand(command, employeeNode, current);
            Department department = departmentMapper.selectById(command.departmentId());
            if (department == null) {
                throw new BusinessException(OrganizationErrorCode.DEPARTMENT_NOT_FOUND, "目标部门不存在");
            }
            validatePosition(command.positionId(), command.departmentId());
            OrganizationNode departmentNode = findDepartmentNode(command.departmentId());
            OrganizationNodeRelation parent = requireCurrentRelation(departmentNode.getId());
            if (employeeNode == null) {
                employeeNode = newEmployeeNode(command.employeeId());
                nodeMapper.insert(employeeNode);
            } else if (!OrganizationNodeStatus.ACTIVE.name().equals(employeeNode.getStatus())) {
                employeeNode.setStatus(OrganizationNodeStatus.ACTIVE.name());
                employeeNode.setUpdaterId(0L);
                if (nodeMapper.updateById(employeeNode) != 1) throw relationConflict();
            }
            int nextVersion = current == null ? 0 : current.getVersion() + 1;
            if (current != null) closeCurrent(current, command);
            OrganizationNodeRelation replacement = newRelation(employeeNode.getId(), departmentNode.getId(), parent,
                    command.effectiveTime(), nextVersion);
            relationMapper.insert(replacement);
            relationVersion = nextVersion;
            affected.add(command.departmentId());
        }

        String organizationVersion = versionService.encode(revision);
        outboxService.recordChange("EMPLOYEE_RELATION_CHANGED", organizationVersion, command.effectiveTime(),
                affected, Set.of(command.employeeId()), command.requestId(), 0L);
        return new EmployeeRelationChangeResult(relationVersion, organizationVersion, affected);
    }

    private void requireExpectedVersion(EmployeeRelationChangeCommand command) {
        if ((command.changeType() == EmployeeRelationChangeType.REGULARIZATION
                || command.changeType() == EmployeeRelationChangeType.RESIGNATION_APPROVED
                || command.changeType() == EmployeeRelationChangeType.TRANSFER
                || command.changeType() == EmployeeRelationChangeType.LEAVE)
                && command.expectedRelationVersion() == null) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_VERSION_CONFLICT,
                    "必须提供当前员工组织关系版本");
        }
    }

    private Set<Long> affectedDepartments(OrganizationNodeRelation current) {
        Set<Long> affected = new LinkedHashSet<>();
        if (current != null && current.getParentNodeId() != null) {
            OrganizationNode oldParent = nodeMapper.selectById(current.getParentNodeId());
            if (oldParent != null && OrganizationNodeType.DEPARTMENT.name().equals(oldParent.getNodeType())) {
                affected.add(oldParent.getBusinessId());
            }
        }
        return affected;
    }

    private void validateEstablishCommand(EmployeeRelationChangeCommand command, OrganizationNode employeeNode,
                                          OrganizationNodeRelation current) {
        if (command.departmentId() == null) {
            throw new BusinessException(OrganizationErrorCode.DEPARTMENT_NOT_FOUND, "目标部门不能为空");
        }
        if (command.changeType() == EmployeeRelationChangeType.ENTRY && current != null) {
            throw new BusinessException(OrganizationErrorCode.NODE_ALREADY_ASSIGNED, "员工已存在当前组织关系");
        }
        if (command.changeType() == EmployeeRelationChangeType.TRANSFER) {
            requireExistingRelation(current, "调岗员工缺少当前组织关系");
        }
        if (command.changeType() == EmployeeRelationChangeType.REHIRE && employeeNode == null) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "复职员工缺少历史组织节点");
        }
    }

    private void requireExistingRelation(OrganizationNodeRelation current, String message) {
        if (current == null) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, message);
        }
    }

    private int closeCurrent(OrganizationNodeRelation current, EmployeeRelationChangeCommand command) {
        int nextVersion = current.getVersion() + 1;
        current.setCurrentFlag(0);
        current.setEffectiveEndTime(command.effectiveTime());
        current.setUpdaterId(0L);
        if (relationMapper.updateById(current) != 1) throw relationConflict();
        return nextVersion;
    }

    private OrganizationNode newEmployeeNode(Long employeeId) {
        OrganizationNode node = new OrganizationNode();
        node.setId(IdWorker.getId());
        node.setNodeType(OrganizationNodeType.EMPLOYEE.name());
        node.setBusinessId(employeeId);
        node.setStatus(OrganizationNodeStatus.ACTIVE.name());
        node.setVersion(0);
        node.setIsDeleted(0);
        node.setCreatorId(0L);
        node.setUpdaterId(0L);
        return node;
    }

    private OrganizationNodeRelation newRelation(Long employeeNodeId, Long departmentNodeId,
                                                 OrganizationNodeRelation parent, java.time.LocalDateTime effectiveTime,
                                                 int relationVersion) {
        OrganizationNodeRelation replacement = new OrganizationNodeRelation();
        replacement.setId(IdWorker.getId());
        replacement.setParentNodeId(departmentNodeId);
        replacement.setChildNodeId(employeeNodeId);
        replacement.setRelationType("PRIMARY");
        replacement.setSortOrder(0);
        replacement.setNodeLevel(parent.getNodeLevel() + 1);
        replacement.setDepartmentLevel(null);
        replacement.setNodePath(parent.getNodePath() + employeeNodeId + "/");
        replacement.setEffectiveStartTime(effectiveTime);
        replacement.setCurrentFlag(1);
        replacement.setVersion(relationVersion);
        replacement.setCreatorId(0L);
        replacement.setUpdaterId(0L);
        return replacement;
    }

    private void validatePosition(Long positionId, Long departmentId) {
        if (positionId == null) return;
        Position position = positionMapper.selectById(positionId);
        if (position == null || (position.getDepartmentId() != null && !Objects.equals(position.getDepartmentId(), departmentId))) {
            throw new BusinessException(OrganizationErrorCode.POSITION_NOT_FOUND, "职位不存在或不属于目标部门");
        }
    }

    private OrganizationNode findEmployeeNode(Long employeeId) {
        return nodeMapper.selectOne(new LambdaQueryWrapper<OrganizationNode>()
                .eq(OrganizationNode::getNodeType, OrganizationNodeType.EMPLOYEE.name())
                .eq(OrganizationNode::getBusinessId, employeeId));
    }

    private OrganizationNode findDepartmentNode(Long departmentId) {
        OrganizationNode node = nodeMapper.selectOne(new LambdaQueryWrapper<OrganizationNode>()
                .eq(OrganizationNode::getNodeType, OrganizationNodeType.DEPARTMENT.name())
                .eq(OrganizationNode::getBusinessId, departmentId));
        if (node == null) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "目标部门缺少组织节点");
        }
        return node;
    }

    private OrganizationNodeRelation requireCurrentRelation(Long nodeId) {
        OrganizationNodeRelation relation = relationMapper.selectCurrentForUpdate(nodeId);
        if (relation == null) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "目标部门缺少当前组织关系");
        }
        return relation;
    }

    private BusinessException relationConflict() {
        return new BusinessException(OrganizationErrorCode.ORGANIZATION_VERSION_CONFLICT, "员工组织关系已变更，请刷新后重试");
    }
}
