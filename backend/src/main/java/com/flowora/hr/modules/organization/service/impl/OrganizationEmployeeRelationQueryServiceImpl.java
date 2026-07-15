package com.flowora.hr.modules.organization.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;
import com.flowora.hr.modules.organization.entity.OrganizationNode;
import com.flowora.hr.modules.organization.entity.OrganizationNodeRelation;
import com.flowora.hr.modules.organization.enums.OrganizationNodeType;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeRelationMapper;
import com.flowora.hr.modules.organization.service.OrganizationEmployeeRelationQueryService;
import com.flowora.hr.modules.organization.vo.EmployeeCurrentRelationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OrganizationEmployeeRelationQueryServiceImpl implements OrganizationEmployeeRelationQueryService {
    private final OrganizationNodeMapper nodeMapper;
    private final OrganizationNodeRelationMapper relationMapper;

    @Override
    public EmployeeCurrentRelationVO current(Long employeeId) {
        OrganizationNode employeeNode = nodeMapper.selectOne(new LambdaQueryWrapper<OrganizationNode>()
                .eq(OrganizationNode::getNodeType, OrganizationNodeType.EMPLOYEE.name())
                .eq(OrganizationNode::getBusinessId, employeeId));
        if (employeeNode == null) throw missing();
        OrganizationNodeRelation relation = relationMapper.selectOne(new LambdaQueryWrapper<OrganizationNodeRelation>()
                .eq(OrganizationNodeRelation::getChildNodeId, employeeNode.getId())
                .eq(OrganizationNodeRelation::getRelationType, "PRIMARY")
                .eq(OrganizationNodeRelation::getCurrentFlag, 1));
        if (relation == null) throw missing();
        OrganizationNode department = nodeMapper.selectById(relation.getParentNodeId());
        if (department == null || !OrganizationNodeType.DEPARTMENT.name().equals(department.getNodeType())) throw missing();
        return new EmployeeCurrentRelationVO(employeeId, department.getBusinessId(), relation.getVersion());
    }

    private BusinessException missing() {
        return new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "员工缺少当前组织关系");
    }
}
