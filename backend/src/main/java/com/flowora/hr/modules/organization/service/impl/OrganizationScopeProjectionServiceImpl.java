package com.flowora.hr.modules.organization.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.entity.OrganizationNode;
import com.flowora.hr.modules.organization.entity.OrganizationNodeRelation;
import com.flowora.hr.modules.organization.enums.OrganizationNodeStatus;
import com.flowora.hr.modules.organization.enums.OrganizationNodeType;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeRelationMapper;
import com.flowora.hr.modules.organization.service.OrganizationScopeProjectionService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class OrganizationScopeProjectionServiceImpl implements OrganizationScopeProjectionService {
    private final OrganizationNodeMapper nodeMapper;
    private final OrganizationNodeRelationMapper relationMapper;

    public OrganizationScopeProjectionServiceImpl(OrganizationNodeMapper nodeMapper,
                                                  OrganizationNodeRelationMapper relationMapper) {
        this.nodeMapper = nodeMapper;
        this.relationMapper = relationMapper;
    }

    @Override
    public Set<Long> descendantDepartmentIds(Long rootDepartmentId, LocalDateTime effectiveTime) {
        if (rootDepartmentId == null) throw new BusinessException(2_03_001, "数据范围根部门不能为空");
        LocalDateTime at = effectiveTime == null ? LocalDateTime.now() : effectiveTime;
        OrganizationNode root = nodeMapper.selectOne(new LambdaQueryWrapper<OrganizationNode>()
                .eq(OrganizationNode::getNodeType, OrganizationNodeType.DEPARTMENT.name())
                .eq(OrganizationNode::getBusinessId, rootDepartmentId)
                .eq(OrganizationNode::getStatus, OrganizationNodeStatus.ACTIVE.name()));
        if (root == null) throw new BusinessException(2_03_001, "数据范围根部门不存在或无效");
        var relations = relationMapper.selectEffectiveAt(at);
        OrganizationNodeRelation rootRelation = relations.stream()
                .filter(relation -> root.getId().equals(relation.getChildNodeId()))
                .findFirst().orElseThrow(() -> new BusinessException(2_03_001, "数据范围根部门关系不存在"));
        Set<Long> nodeIds = relations.stream()
                .filter(relation -> relation.getNodePath().startsWith(rootRelation.getNodePath()))
                .map(OrganizationNodeRelation::getChildNodeId)
                .collect(Collectors.toSet());
        return nodeIds.isEmpty() ? Set.of(rootDepartmentId) : nodeMapper.selectBatchIds(nodeIds).stream()
                .filter(node -> OrganizationNodeType.DEPARTMENT.name().equals(node.getNodeType()))
                .filter(node -> OrganizationNodeStatus.ACTIVE.name().equals(node.getStatus()))
                .map(OrganizationNode::getBusinessId)
                .collect(Collectors.toUnmodifiableSet());
    }
}
