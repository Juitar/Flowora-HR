package com.flowora.hr.modules.organization.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;
import com.flowora.hr.modules.organization.dto.CreateDepartmentRequest;
import com.flowora.hr.modules.organization.dto.MoveDepartmentRequest;
import com.flowora.hr.modules.organization.entity.Department;
import com.flowora.hr.modules.organization.entity.OrganizationNode;
import com.flowora.hr.modules.organization.entity.OrganizationNodeRelation;
import com.flowora.hr.modules.organization.integration.CurrentOperatorProvider;
import com.flowora.hr.modules.organization.integration.EmployeeOrganizationGateway;
import com.flowora.hr.modules.organization.integration.OrganizationDataScopeGateway;
import com.flowora.hr.modules.organization.mapper.DepartmentMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeRelationMapper;
import com.flowora.hr.modules.organization.service.impl.DepartmentServiceImpl;
import com.flowora.hr.modules.organization.vo.DepartmentVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceImplTest {
    @Mock private DepartmentMapper departmentMapper;
    @Mock private OrganizationNodeMapper nodeMapper;
    @Mock private OrganizationNodeRelationMapper relationMapper;
    @Mock private OrganizationVersionService versionService;
    @Mock private OrganizationOutboxService outboxService;
    @Mock private EmployeeOrganizationGateway employeeGateway;
    @Mock private CurrentOperatorProvider operatorProvider;
    @Mock private OrganizationDataScopeGateway dataScopeGateway;
    @Mock private OrganizationCacheService cacheService;
    private DepartmentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DepartmentServiceImpl(departmentMapper, nodeMapper, relationMapper, versionService,
                outboxService, employeeGateway, dataScopeGateway, cacheService, operatorProvider);
    }

    @Test
    void createsRootDepartmentNodeRelationAndSingleRevision() {
        when(departmentMapper.selectCount(any())).thenReturn(0L);
        when(operatorProvider.operatorId()).thenReturn(9001L);
        when(versionService.lockAndIncrement(9001L)).thenReturn(2L);
        when(versionService.encode(2L)).thenReturn("org-2");

        DepartmentVO result = service.create(new CreateDepartmentRequest(
                "测试中心", null, null, null, 10, "测试部门"));

        ArgumentCaptor<Department> department = ArgumentCaptor.forClass(Department.class);
        ArgumentCaptor<OrganizationNode> node = ArgumentCaptor.forClass(OrganizationNode.class);
        ArgumentCaptor<OrganizationNodeRelation> relation = ArgumentCaptor.forClass(OrganizationNodeRelation.class);
        verify(departmentMapper).insert(department.capture());
        verify(nodeMapper).insert(node.capture());
        verify(relationMapper).insert(relation.capture());
        verify(versionService).lockAndIncrement(9001L);
        verify(outboxService).recordChange(eq("DEPARTMENT_CREATED"), eq("org-2"), any(), any(), any(), any(), eq(9001L));

        assertEquals("00", department.getValue().getCode());
        assertEquals(1, department.getValue().getLevel());
        assertEquals("DEPARTMENT", node.getValue().getNodeType());
        assertEquals(1, relation.getValue().getNodeLevel());
        assertEquals(result.id(), department.getValue().getId());
    }

    @Test
    void rejectsCreatingSixthDepartmentLevel() {
        Department parent = new Department();
        parent.setId(10L);
        parent.setLevel(5);
        parent.setDeptPath("/10/");
        when(departmentMapper.selectById(10L)).thenReturn(parent);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.create(new CreateDepartmentRequest("六级部门", null, 10L, null, 1, null)));

        assertEquals(OrganizationErrorCode.DEPARTMENT_LEVEL_EXCEEDED, exception.getCode());
        verify(departmentMapper, never()).insert(any(Department.class));
    }

    @Test
    void rejectsCreatingDepartmentWhenAllTwoDigitCodesAreOccupied() {
        List<Department> occupied = new ArrayList<>();
        for (int value = 0; value < 100; value++) {
            Department department = new Department();
            department.setCode(String.format("%02d", value));
            occupied.add(department);
        }
        when(departmentMapper.selectAllIncludingDeleted()).thenReturn(occupied);
        when(operatorProvider.operatorId()).thenReturn(9001L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.create(new CreateDepartmentRequest("编码耗尽", null, null, null, 1, null)));

        assertEquals(OrganizationErrorCode.DEPARTMENT_CODE_EXISTS, exception.getCode());
        verify(departmentMapper, never()).insert(any(Department.class));
    }

    @Test
    void movePreservesOldSubtreeRelationsAndCreatesNewSnapshotRows() {
        Department source = department(1L, 2, "/10/1/");
        Department target = department(2L, 1, "/2/");
        OrganizationNode sourceNode = node(101L, 1L, "DEPARTMENT");
        OrganizationNode targetNode = node(102L, 2L, "DEPARTMENT");
        OrganizationNode employeeNode = node(201L, 3001L, "EMPLOYEE");
        OrganizationNodeRelation sourceRelation = relation(301L, 100L, 101L, "/100/101/", 2, 2, 3);
        OrganizationNodeRelation targetRelation = relation(302L, null, 102L, "/102/", 1, 1, 1);
        OrganizationNodeRelation employeeRelation = relation(303L, 101L, 201L,
                "/100/101/201/", 3, null, 2);
        when(operatorProvider.operatorId()).thenReturn(9001L);
        when(departmentMapper.selectById(1L)).thenReturn(source);
        when(departmentMapper.selectById(2L)).thenReturn(target);
        when(nodeMapper.selectOne(any())).thenReturn(sourceNode, targetNode);
        when(relationMapper.selectCurrentForUpdate(101L)).thenReturn(sourceRelation);
        when(relationMapper.selectCurrentForUpdate(102L)).thenReturn(targetRelation);
        when(relationMapper.selectCurrentSubtree("/100/101/"))
                .thenReturn(List.of(sourceRelation, employeeRelation));
        when(relationMapper.updateById(any(OrganizationNodeRelation.class))).thenReturn(1);
        when(nodeMapper.selectBatchIds(any())).thenReturn(List.of(sourceNode, employeeNode));
        when(departmentMapper.selectBatchIds(any())).thenReturn(List.of(source));
        when(departmentMapper.updateById(source)).thenReturn(1);
        when(versionService.incrementLocked(9001L)).thenReturn(9L);
        when(versionService.encode(9L)).thenReturn("org-9");

        service.move(1L, new MoveDepartmentRequest(2L, 50, "org-8"));

        ArgumentCaptor<OrganizationNodeRelation> inserted = ArgumentCaptor.forClass(OrganizationNodeRelation.class);
        verify(relationMapper, org.mockito.Mockito.times(2)).insert(inserted.capture());
        assertEquals(0, sourceRelation.getCurrentFlag());
        assertEquals(0, employeeRelation.getCurrentFlag());
        assertEquals("/102/101/", inserted.getAllValues().get(0).getNodePath());
        assertEquals("/102/101/201/", inserted.getAllValues().get(1).getNodePath());
        assertEquals(4, inserted.getAllValues().get(0).getVersion());
        assertEquals(3, inserted.getAllValues().get(1).getVersion());
        verify(versionService).lockAndVerify("org-8");
        verify(versionService).incrementLocked(9001L);
    }

    private Department department(long id, int level, String path) {
        Department department = new Department();
        department.setId(id);
        department.setName("部门" + id);
        department.setCode("D" + id);
        department.setLevel(level);
        department.setDeptPath(path);
        department.setSortOrder(10);
        return department;
    }

    private OrganizationNode node(long id, long businessId, String type) {
        OrganizationNode node = new OrganizationNode();
        node.setId(id);
        node.setBusinessId(businessId);
        node.setNodeType(type);
        return node;
    }

    private OrganizationNodeRelation relation(long id, Long parentId, long childId, String path,
                                               int nodeLevel, Integer departmentLevel, int version) {
        OrganizationNodeRelation relation = new OrganizationNodeRelation();
        relation.setId(id);
        relation.setParentNodeId(parentId);
        relation.setChildNodeId(childId);
        relation.setRelationType("PRIMARY");
        relation.setNodePath(path);
        relation.setNodeLevel(nodeLevel);
        relation.setDepartmentLevel(departmentLevel);
        relation.setSortOrder(10);
        relation.setCurrentFlag(1);
        relation.setVersion(version);
        return relation;
    }
}
