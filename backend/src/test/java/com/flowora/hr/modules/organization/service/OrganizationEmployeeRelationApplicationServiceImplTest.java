package com.flowora.hr.modules.organization.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.dto.EmployeeRelationChangeCommand;
import com.flowora.hr.modules.organization.entity.Department;
import com.flowora.hr.modules.organization.entity.OrganizationNode;
import com.flowora.hr.modules.organization.entity.OrganizationNodeRelation;
import com.flowora.hr.modules.organization.enums.EmployeeRelationChangeType;
import com.flowora.hr.modules.organization.mapper.DepartmentMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeRelationMapper;
import com.flowora.hr.modules.organization.mapper.PositionMapper;
import com.flowora.hr.modules.organization.service.impl.OrganizationEmployeeRelationApplicationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganizationEmployeeRelationApplicationServiceImplTest {
    @Mock private DepartmentMapper departmentMapper;
    @Mock private PositionMapper positionMapper;
    @Mock private OrganizationNodeMapper nodeMapper;
    @Mock private OrganizationNodeRelationMapper relationMapper;
    @Mock private OrganizationVersionService versionService;
    @Mock private OrganizationOutboxService outboxService;
    private OrganizationEmployeeRelationApplicationServiceImpl service;
    private final LocalDateTime effectiveTime = LocalDateTime.of(2026, 7, 15, 0, 0);

    @BeforeEach
    void setUp() {
        service = new OrganizationEmployeeRelationApplicationServiceImpl(departmentMapper, positionMapper, nodeMapper,
                relationMapper, versionService, outboxService);
        lenient().when(versionService.lockAndIncrement(0L)).thenReturn(43L);
        lenient().when(versionService.encode(43L)).thenReturn("org-43");
    }

    @Test
    void regularizationKeepsCurrentRelationAndOnlyAdvancesGlobalRevision() {
        OrganizationNode employee = employeeNode("ACTIVE");
        OrganizationNode department = departmentNode(10L, 100L);
        OrganizationNodeRelation current = relation(500L, 100L, 7);
        when(nodeMapper.selectOne(any())).thenReturn(employee);
        when(relationMapper.selectCurrentForUpdate(300L)).thenReturn(current);
        when(nodeMapper.selectById(100L)).thenReturn(department);

        var result = service.applyChange(command(EmployeeRelationChangeType.REGULARIZATION, 10L, 7));

        assertEquals(7, result.relationVersion());
        assertEquals("org-43", result.organizationVersion());
        verify(relationMapper, never()).updateById(any(OrganizationNodeRelation.class));
        verify(relationMapper, never()).insert(any(OrganizationNodeRelation.class));
        verify(versionService).lockAndIncrement(0L);
    }

    @Test
    void resignationApprovalKeepsRelationAndPublishesOrganizationChange() {
        OrganizationNode employee = employeeNode("ACTIVE");
        OrganizationNode department = departmentNode(10L, 100L);
        OrganizationNodeRelation current = relation(500L, 100L, 7);
        when(nodeMapper.selectOne(any())).thenReturn(employee);
        when(relationMapper.selectCurrentForUpdate(300L)).thenReturn(current);
        when(nodeMapper.selectById(100L)).thenReturn(department);

        var result = service.applyChange(command(EmployeeRelationChangeType.RESIGNATION_APPROVED, null, 7));

        assertEquals(7, result.relationVersion());
        assertEquals("org-43", result.organizationVersion());
        verify(outboxService).recordChange("EMPLOYEE_RELATION_CHANGED", "org-43", effectiveTime,
                java.util.Set.of(10L), java.util.Set.of(3001L), "REQ-1", 0L);
        verify(relationMapper, never()).updateById(any(OrganizationNodeRelation.class));
    }

    @Test
    void transferClosesOldRelationAndCarriesForwardRelationVersion() {
        OrganizationNode employee = employeeNode("ACTIVE");
        OrganizationNode oldDepartment = departmentNode(10L, 100L);
        OrganizationNode newDepartment = departmentNode(20L, 200L);
        OrganizationNodeRelation current = relation(500L, 100L, 7);
        OrganizationNodeRelation parent = relation(600L, null, 3);
        parent.setChildNodeId(200L);
        parent.setNodePath("/200/");
        parent.setNodeLevel(2);
        when(nodeMapper.selectOne(any())).thenReturn(employee, newDepartment);
        when(relationMapper.selectCurrentForUpdate(300L)).thenReturn(current);
        when(nodeMapper.selectById(100L)).thenReturn(oldDepartment);
        when(departmentMapper.selectById(20L)).thenReturn(new Department());
        when(relationMapper.selectCurrentForUpdate(200L)).thenReturn(parent);
        when(relationMapper.updateById(current)).thenReturn(1);

        var result = service.applyChange(command(EmployeeRelationChangeType.TRANSFER, 20L, 7));

        ArgumentCaptor<OrganizationNodeRelation> inserted = ArgumentCaptor.forClass(OrganizationNodeRelation.class);
        verify(relationMapper).insert(inserted.capture());
        assertEquals(8, result.relationVersion());
        assertEquals(8, inserted.getValue().getVersion());
        assertEquals(200L, inserted.getValue().getParentNodeId());
        assertEquals(0, current.getCurrentFlag());
    }

    @Test
    void leaveRequiresAndClosesCurrentRelation() {
        OrganizationNode employee = employeeNode("ACTIVE");
        OrganizationNode oldDepartment = departmentNode(10L, 100L);
        OrganizationNodeRelation current = relation(500L, 100L, 4);
        when(nodeMapper.selectOne(any())).thenReturn(employee);
        when(relationMapper.selectCurrentForUpdate(300L)).thenReturn(current);
        when(nodeMapper.selectById(100L)).thenReturn(oldDepartment);
        when(relationMapper.updateById(current)).thenReturn(1);
        when(nodeMapper.updateById(employee)).thenReturn(1);

        var result = service.applyChange(command(EmployeeRelationChangeType.LEAVE, null, 4));

        assertEquals(5, result.relationVersion());
        assertEquals("INACTIVE", employee.getStatus());
        verify(relationMapper, never()).insert(any(OrganizationNodeRelation.class));
    }

    @Test
    void entryRejectsEmployeeThatAlreadyHasCurrentRelation() {
        OrganizationNode employee = employeeNode("ACTIVE");
        OrganizationNodeRelation current = relation(500L, 100L, 1);
        when(nodeMapper.selectOne(any())).thenReturn(employee);
        when(relationMapper.selectCurrentForUpdate(300L)).thenReturn(current);
        when(nodeMapper.selectById(100L)).thenReturn(departmentNode(10L, 100L));

        assertThrows(BusinessException.class,
                () -> service.applyChange(command(EmployeeRelationChangeType.ENTRY, 20L, 1)));

        verify(relationMapper, never()).insert(any(OrganizationNodeRelation.class));
    }

    @Test
    void transferRequiresExpectedRelationVersion() {
        EmployeeRelationChangeCommand command = new EmployeeRelationChangeCommand(3001L, 20L, null,
                effectiveTime, EmployeeRelationChangeType.TRANSFER, null, "PROC-1", "REQ-1");

        assertThrows(BusinessException.class, () -> service.applyChange(command));

        verify(nodeMapper, never()).selectOne(any());
    }

    private EmployeeRelationChangeCommand command(EmployeeRelationChangeType type, Long departmentId, Integer version) {
        return new EmployeeRelationChangeCommand(3001L, departmentId, null, effectiveTime, type, version,
                "PROC-1", "REQ-1");
    }

    private OrganizationNode employeeNode(String status) {
        OrganizationNode node = new OrganizationNode();
        node.setId(300L);
        node.setNodeType("EMPLOYEE");
        node.setBusinessId(3001L);
        node.setStatus(status);
        node.setVersion(0);
        return node;
    }

    private OrganizationNode departmentNode(long departmentId, long nodeId) {
        OrganizationNode node = new OrganizationNode();
        node.setId(nodeId);
        node.setNodeType("DEPARTMENT");
        node.setBusinessId(departmentId);
        node.setStatus("ACTIVE");
        return node;
    }

    private OrganizationNodeRelation relation(long id, Long parentNodeId, int version) {
        OrganizationNodeRelation relation = new OrganizationNodeRelation();
        relation.setId(id);
        relation.setParentNodeId(parentNodeId);
        relation.setChildNodeId(300L);
        relation.setRelationType("PRIMARY");
        relation.setNodePath("/100/300/");
        relation.setNodeLevel(3);
        relation.setSortOrder(10);
        relation.setCurrentFlag(1);
        relation.setVersion(version);
        return relation;
    }
}
