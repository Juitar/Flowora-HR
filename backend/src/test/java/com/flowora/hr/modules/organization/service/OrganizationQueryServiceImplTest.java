package com.flowora.hr.modules.organization.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.dto.ValidateOrganizationRequest;
import com.flowora.hr.modules.organization.entity.Department;
import com.flowora.hr.modules.organization.entity.OrganizationNode;
import com.flowora.hr.modules.organization.entity.OrganizationNodeRelation;
import com.flowora.hr.modules.organization.enums.OrganizationLoadMode;
import com.flowora.hr.modules.organization.integration.EmployeeOrganizationGateway;
import com.flowora.hr.modules.organization.integration.EmployeeSummary;
import com.flowora.hr.modules.organization.integration.OrganizationDataScopeGateway;
import com.flowora.hr.modules.organization.integration.ResolvedDataScope;
import com.flowora.hr.modules.organization.mapper.DepartmentMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeRelationMapper;
import com.flowora.hr.modules.organization.mapper.PositionMapper;
import com.flowora.hr.modules.organization.service.impl.OrganizationQueryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganizationQueryServiceImplTest {
    @Mock private DepartmentMapper departmentMapper;
    @Mock private PositionMapper positionMapper;
    @Mock private OrganizationNodeMapper nodeMapper;
    @Mock private OrganizationNodeRelationMapper relationMapper;
    @Mock private OrganizationVersionService versionService;
    @Mock private EmployeeOrganizationGateway employeeGateway;
    @Mock private OrganizationDataScopeGateway dataScopeGateway;
    @Mock private OrganizationCacheService cacheService;
    private OrganizationQueryServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new OrganizationQueryServiceImpl(departmentMapper, positionMapper, nodeMapper, relationMapper,
                versionService, employeeGateway, dataScopeGateway, cacheService);
        lenient().when(dataScopeGateway.resolve(anyString())).thenReturn(new ResolvedDataScope(true, false, Set.of()));
        lenient().when(versionService.currentVersion()).thenReturn("org-8");
    }

    @Test
    void departmentProjectionUsesUnifiedRelationsWithoutEmployeeDependency() {
        OrganizationNode rootNode = node(101L, 1L, "DEPARTMENT");
        OrganizationNode childNode = node(102L, 2L, "DEPARTMENT");
        OrganizationNodeRelation rootRelation = relation(201L, null, 101L, "/101/", 1, 1, 10);
        OrganizationNodeRelation childRelation = relation(202L, 101L, 102L, "/101/102/", 2, 2, 20);
        Department root = department(1L, "总部", "HQ");
        Department child = department(2L, "研发", "RD");
        child.setParentId(999L);
        child.setDeptPath("/999/2/");

        when(cacheService.get(anyString(), eq(OrganizationQueryServiceImpl.DepartmentTreeCache.class)))
                .thenReturn(Optional.empty());
        when(relationMapper.selectEffectiveAt(any())).thenReturn(List.of(rootRelation, childRelation));
        when(nodeMapper.selectIncludingDeletedByIds(any())).thenReturn(List.of(rootNode, childNode));
        when(departmentMapper.selectAllIncludingDeleted()).thenReturn(List.of(root, child));

        var result = service.departmentTree(null);

        assertEquals(1, result.size());
        assertEquals(1L, result.getFirst().id());
        assertEquals(1L, result.getFirst().children().getFirst().parentId());
        assertEquals("/1/2/", result.getFirst().children().getFirst().deptPath());
        verify(dataScopeGateway).resolve("org:dept:view");
        verify(employeeGateway, never()).batchSummaries(any(), any());
    }

    @Test
    void historicalChildrenPassEffectiveTimeToEmployeeGateway() {
        LocalDateTime effectiveTime = LocalDateTime.of(2026, 6, 1, 0, 0);
        OrganizationNode departmentNode = node(101L, 1L, "DEPARTMENT");
        OrganizationNode employeeNode = node(103L, 3001L, "EMPLOYEE");
        OrganizationNodeRelation departmentRelation = relation(201L, null, 101L, "/101/", 1, 1, 10);
        OrganizationNodeRelation employeeRelation = relation(203L, 101L, 103L, "/101/103/", 2, null, 15);
        Department department = department(1L, "总部", "HQ");
        EmployeeSummary summary = new EmployeeSummary(3001L, "E001", "张三", 1L, 9L,
                "工程师", "P5", "REGULAR");

        when(relationMapper.selectEffectiveAt(effectiveTime)).thenReturn(List.of(departmentRelation, employeeRelation));
        when(nodeMapper.selectIncludingDeletedByIds(any())).thenReturn(List.of(departmentNode, employeeNode));
        when(departmentMapper.selectAllIncludingDeleted()).thenReturn(List.of(department));
        when(employeeGateway.batchSummaries(any(), eq(effectiveTime))).thenReturn(Map.of(3001L, summary));

        var result = service.children(101L, null, 100, effectiveTime);

        assertEquals(1, result.records().size());
        assertEquals("E001", result.records().getFirst().employeeNo());
        verify(dataScopeGateway).resolve("org:tree:history:view");
        verify(employeeGateway).batchSummaries(any(), eq(effectiveTime));
    }

    @Test
    void reportDepartmentNamesResolvesLogicallyDeletedDepartmentAtHistoricalTimeWithoutSecurityScope() {
        LocalDateTime effectiveTime = LocalDateTime.of(2026, 6, 30, 23, 59, 59);
        Department headquarters = department(1L, "总部", "HQ");
        Department mergedResearch = department(2L, "研发", "RD");
        mergedResearch.setIsDeleted(1);
        OrganizationNode headquartersNode = node(101L, 1L, "DEPARTMENT");
        OrganizationNode mergedResearchNode = node(102L, 2L, "DEPARTMENT");
        mergedResearchNode.setStatus("INACTIVE");
        when(relationMapper.selectEffectiveAt(effectiveTime)).thenReturn(List.of(
                relation(201L, null, 101L, "/101/", 1, 1, 10),
                relation(202L, 101L, 102L, "/101/102/", 2, 2, 20)));
        when(nodeMapper.selectIncludingDeletedByIds(any())).thenReturn(List.of(headquartersNode, mergedResearchNode));
        when(departmentMapper.selectAllIncludingDeleted()).thenReturn(List.of(headquarters, mergedResearch));

        Map<Long, String> result = service.reportDepartmentNames(Set.of(2L, 1L), effectiveTime);

        assertEquals(Map.of(1L, "总部", 2L, "研发"), result);
        verify(dataScopeGateway, never()).resolve(anyString());
        verify(relationMapper).selectEffectiveAt(effectiveTime);
    }

    @Test
    void reportDepartmentNamesRejectsInvalidAndMissingIds() {
        assertEquals(Map.of(), service.reportDepartmentNames(Set.of(), null));
        assertThrows(BusinessException.class, () -> service.reportDepartmentNames(Set.of(-1L), null));
        when(relationMapper.selectEffectiveAt(any())).thenReturn(List.of());
        assertThrows(BusinessException.class, () -> service.reportDepartmentNames(Set.of(99L), null));
        verify(dataScopeGateway, never()).resolve(anyString());
    }

    @Test
    void rejectsEmployeeSummaryWhoseDepartmentDiffersFromPrimaryRelation() {
        OrganizationNode departmentNode = node(101L, 1L, "DEPARTMENT");
        OrganizationNode employeeNode = node(103L, 3001L, "EMPLOYEE");
        OrganizationNodeRelation departmentRelation = relation(201L, null, 101L, "/101/", 1, 1, 10);
        OrganizationNodeRelation employeeRelation = relation(203L, 101L, 103L, "/101/103/", 2, null, 15);
        Department department = department(1L, "总部", "HQ");
        EmployeeSummary inconsistent = new EmployeeSummary(3001L, "E001", "张三", 2L, 9L,
                "工程师", "P5", "REGULAR");

        when(cacheService.get(anyString(), eq(com.flowora.hr.modules.organization.vo.OrganizationChildrenVO.class)))
                .thenReturn(Optional.empty());
        when(relationMapper.selectEffectiveAt(any())).thenReturn(List.of(departmentRelation, employeeRelation));
        when(nodeMapper.selectIncludingDeletedByIds(any())).thenReturn(List.of(departmentNode, employeeNode));
        when(departmentMapper.selectAllIncludingDeleted()).thenReturn(List.of(department));
        when(employeeGateway.batchSummaries(any(), any())).thenReturn(Map.of(3001L, inconsistent));

        assertThrows(BusinessException.class, () -> service.children(101L, null, 100, null));

        verify(cacheService, never()).put(anyString(), any(), any());
    }

    @Test
    void rejectsUnboundedFullModeAndUnknownEmployeeStatusBeforeReadingData() {
        assertThrows(BusinessException.class, () -> service.tree(null, 2, true, Set.of(), null,
                OrganizationLoadMode.FULL));
        assertThrows(BusinessException.class, () -> service.tree(101L, 2, true, Set.of("UNKNOWN"), null,
                OrganizationLoadMode.LAZY));
        verify(relationMapper, never()).selectEffectiveAt(any());
    }

    @Test
    void validationUsesEffectiveRelationsInsteadOfCompatibilityParentFields() {
        LocalDateTime effectiveTime = LocalDateTime.of(2026, 8, 1, 0, 0);
        Department active = department(1L, "总部", "HQ");
        Department inactive = department(2L, "旧部门", "OLD");
        OrganizationNode activeNode = node(101L, 1L, "DEPARTMENT");
        OrganizationNodeRelation activeRelation = relation(201L, null, 101L, "/101/", 1, 1, 10);
        when(relationMapper.selectEffectiveAt(effectiveTime)).thenReturn(List.of(activeRelation));
        when(nodeMapper.selectIncludingDeletedByIds(any())).thenReturn(List.of(activeNode));
        when(departmentMapper.selectAllIncludingDeleted()).thenReturn(List.of(active, inactive));

        var result = service.validate(new ValidateOrganizationRequest(List.of(1L, 2L), List.of(), effectiveTime));

        assertEquals(true, result.departments().getFirst().valid());
        assertEquals(false, result.departments().get(1).valid());
    }

    private OrganizationNode node(long nodeId, long businessId, String type) {
        OrganizationNode node = new OrganizationNode();
        node.setId(nodeId);
        node.setBusinessId(businessId);
        node.setNodeType(type);
        node.setStatus("ACTIVE");
        node.setIsDeleted(0);
        return node;
    }

    private OrganizationNodeRelation relation(long id, Long parentId, long childId, String path,
                                               int nodeLevel, Integer departmentLevel, int order) {
        OrganizationNodeRelation relation = new OrganizationNodeRelation();
        relation.setId(id);
        relation.setParentNodeId(parentId);
        relation.setChildNodeId(childId);
        relation.setRelationType("PRIMARY");
        relation.setNodePath(path);
        relation.setNodeLevel(nodeLevel);
        relation.setDepartmentLevel(departmentLevel);
        relation.setSortOrder(order);
        relation.setCurrentFlag(1);
        relation.setVersion(0);
        return relation;
    }

    private Department department(long id, String name, String code) {
        Department department = new Department();
        department.setId(id);
        department.setName(name);
        department.setCode(code);
        department.setLevel(1);
        department.setDeptPath("/" + id + "/");
        department.setSortOrder(10);
        department.setIsDeleted(0);
        return department;
    }
}
