package com.flowora.hr.modules.organization.service.impl;

import com.flowora.hr.modules.organization.entity.OrganizationNode;
import com.flowora.hr.modules.organization.entity.OrganizationNodeRelation;
import com.flowora.hr.modules.organization.enums.OrganizationNodeStatus;
import com.flowora.hr.modules.organization.enums.OrganizationNodeType;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeRelationMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OrganizationScopeProjectionServiceImplTests {
    @Test
    void returnsOnlyActiveDepartmentsInsideTheRootPath() {
        OrganizationNodeMapper nodes = mock(OrganizationNodeMapper.class);
        OrganizationNodeRelationMapper relations = mock(OrganizationNodeRelationMapper.class);
        OrganizationNode root = node(1L, 10L, OrganizationNodeType.DEPARTMENT, OrganizationNodeStatus.ACTIVE);
        when(nodes.selectOne(any())).thenReturn(root);
        OrganizationNodeRelation rootRelation = relation(1L, "/1/");
        OrganizationNodeRelation childRelation = relation(2L, "/1/2/");
        when(relations.selectEffectiveAt(any())).thenReturn(List.of(rootRelation, childRelation));
        when(nodes.selectBatchIds(any())).thenReturn(List.of(root,
                node(2L, 11L, OrganizationNodeType.DEPARTMENT, OrganizationNodeStatus.ACTIVE),
                node(3L, 100L, OrganizationNodeType.EMPLOYEE, OrganizationNodeStatus.ACTIVE)));

        var result = new OrganizationScopeProjectionServiceImpl(nodes, relations)
                .descendantDepartmentIds(10L, LocalDateTime.now());

        assertThat(result).containsExactlyInAnyOrder(10L, 11L);
    }

    private OrganizationNode node(Long id, Long businessId, OrganizationNodeType type,
                                  OrganizationNodeStatus status) {
        OrganizationNode node = new OrganizationNode();
        node.setId(id);
        node.setBusinessId(businessId);
        node.setNodeType(type.name());
        node.setStatus(status.name());
        return node;
    }

    private OrganizationNodeRelation relation(Long childId, String path) {
        OrganizationNodeRelation relation = new OrganizationNodeRelation();
        relation.setChildNodeId(childId);
        relation.setNodePath(path);
        return relation;
    }
}
