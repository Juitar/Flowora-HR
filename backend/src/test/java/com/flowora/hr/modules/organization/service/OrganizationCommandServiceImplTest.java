package com.flowora.hr.modules.organization.service;

import com.flowora.hr.modules.organization.dto.NodeOrderItem;
import com.flowora.hr.modules.organization.dto.MergeDepartmentPreviewRequest;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.dto.UpdateNodeOrderRequest;
import com.flowora.hr.modules.organization.entity.Department;
import com.flowora.hr.modules.organization.entity.OrganizationNode;
import com.flowora.hr.modules.organization.entity.OrganizationNodeRelation;
import com.flowora.hr.modules.organization.integration.CurrentOperatorProvider;
import com.flowora.hr.modules.organization.integration.EmployeeOrganizationGateway;
import com.flowora.hr.modules.organization.mapper.DepartmentMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeRelationMapper;
import com.flowora.hr.modules.organization.mapper.PositionMapper;
import com.flowora.hr.modules.organization.service.impl.OrganizationCommandServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganizationCommandServiceImplTest {
    @Mock private DepartmentMapper departmentMapper;
    @Mock private OrganizationNodeMapper nodeMapper;
    @Mock private OrganizationNodeRelationMapper relationMapper;
    @Mock private PositionMapper positionMapper;
    @Mock private OrganizationVersionService versionService;
    @Mock private OrganizationOutboxService outboxService;
    @Mock private EmployeeOrganizationGateway employeeGateway;
    @Mock private CurrentOperatorProvider operatorProvider;
    @Mock private RedissonClient redissonClient;
    @Mock private RLock lock;
    @Mock private TransactionTemplate transactionTemplate;
    private OrganizationCommandServiceImpl service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws InterruptedException {
        service = new OrganizationCommandServiceImpl(departmentMapper, nodeMapper, relationMapper, positionMapper, versionService,
                outboxService, employeeGateway, operatorProvider, redissonClient, transactionTemplate);
        lenient().when(redissonClient.getLock("lock:org:order:100")).thenReturn(lock);
        lenient().when(lock.tryLock(0, 30, java.util.concurrent.TimeUnit.SECONDS)).thenReturn(true);
        lenient().when(lock.isHeldByCurrentThread()).thenReturn(true);
        lenient().doAnswer(invocation -> {
            Consumer<TransactionStatus> action = invocation.getArgument(0);
            action.accept(mock(TransactionStatus.class));
            return null;
        }).when(transactionTemplate).executeWithoutResult(any(Consumer.class));
    }

    @Test
    void sortingClosesOldRelationAndInsertsVersionedReplacement() {
        OrganizationNode parent = node(100L, 10L, "DEPARTMENT");
        OrganizationNode child = node(200L, 20L, "DEPARTMENT");
        OrganizationNodeRelation parentRelation = relation(1L, null, 100L, "/100/", 1, 1, 0, 10);
        OrganizationNodeRelation childRelation = relation(2L, 100L, 200L, "/100/200/", 2, 2, 4, 10);
        Department childDepartment = new Department();
        childDepartment.setId(20L);
        when(nodeMapper.selectById(100L)).thenReturn(parent);
        when(relationMapper.selectCurrentForUpdate(100L)).thenReturn(parentRelation);
        when(relationMapper.selectCurrentChildrenForUpdate(100L)).thenReturn(List.of(childRelation));
        when(nodeMapper.selectById(200L)).thenReturn(child);
        when(departmentMapper.selectById(20L)).thenReturn(childDepartment);
        when(departmentMapper.updateById(childDepartment)).thenReturn(1);
        when(relationMapper.updateById(childRelation)).thenReturn(1);
        when(operatorProvider.operatorId()).thenReturn(9001L);
        when(versionService.incrementLocked(9001L)).thenReturn(9L);
        when(versionService.encode(9L)).thenReturn("org-9");

        service.updateOrder(100L, new UpdateNodeOrderRequest(List.of(new NodeOrderItem(200L, 99)), "org-8"));

        ArgumentCaptor<OrganizationNodeRelation> inserted = ArgumentCaptor.forClass(OrganizationNodeRelation.class);
        verify(relationMapper).insert(inserted.capture());
        assertEquals(0, childRelation.getCurrentFlag());
        assertEquals(99, inserted.getValue().getSortOrder());
        assertEquals(5, inserted.getValue().getVersion());
        assertEquals("/100/200/", inserted.getValue().getNodePath());
        verify(versionService).lockAndVerify("org-8");
        verify(versionService).incrementLocked(9001L);
        verify(lock).unlock();
    }

    @Test
    void mergePreviewRejectsSameDepartment() {
        assertThrows(BusinessException.class,
                () -> service.previewMerge(new MergeDepartmentPreviewRequest(10L, 10L)));
    }

    private OrganizationNode node(long id, long businessId, String type) {
        OrganizationNode node = new OrganizationNode();
        node.setId(id);
        node.setBusinessId(businessId);
        node.setNodeType(type);
        return node;
    }

    private OrganizationNodeRelation relation(long id, Long parentId, long childId, String path,
                                               int nodeLevel, Integer departmentLevel, int version, int sortOrder) {
        OrganizationNodeRelation relation = new OrganizationNodeRelation();
        relation.setId(id);
        relation.setParentNodeId(parentId);
        relation.setChildNodeId(childId);
        relation.setRelationType("PRIMARY");
        relation.setNodePath(path);
        relation.setNodeLevel(nodeLevel);
        relation.setDepartmentLevel(departmentLevel);
        relation.setVersion(version);
        relation.setSortOrder(sortOrder);
        relation.setCurrentFlag(1);
        return relation;
    }
}
