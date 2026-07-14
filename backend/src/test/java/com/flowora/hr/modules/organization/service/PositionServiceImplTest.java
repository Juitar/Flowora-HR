package com.flowora.hr.modules.organization.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;
import com.flowora.hr.modules.organization.dto.CreatePositionRequest;
import com.flowora.hr.modules.organization.dto.UpdatePositionRequest;
import com.flowora.hr.modules.organization.entity.Position;
import com.flowora.hr.modules.organization.integration.CurrentOperatorProvider;
import com.flowora.hr.modules.organization.integration.EmployeeOrganizationGateway;
import com.flowora.hr.modules.organization.mapper.DepartmentMapper;
import com.flowora.hr.modules.organization.mapper.PositionMapper;
import com.flowora.hr.modules.organization.service.impl.PositionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PositionServiceImplTest {
    @Mock private PositionMapper positionMapper;
    @Mock private DepartmentMapper departmentMapper;
    @Mock private OrganizationVersionService versionService;
    @Mock private OrganizationOutboxService outboxService;
    @Mock private EmployeeOrganizationGateway employeeGateway;
    @Mock private CurrentOperatorProvider operatorProvider;
    @Mock private OrganizationCacheService cacheService;
    private PositionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PositionServiceImpl(positionMapper, departmentMapper, versionService, outboxService,
                employeeGateway, operatorProvider, cacheService);
    }

    @Test
    void createsPositionAndAdvancesRevisionOnce() {
        when(positionMapper.selectCount(any())).thenReturn(0L);
        when(operatorProvider.operatorId()).thenReturn(9001L);
        when(versionService.lockAndIncrement(9001L)).thenReturn(5L);
        when(versionService.encode(5L)).thenReturn("org-5");

        service.create(new CreatePositionRequest("Java工程师", "P", null, null, "P3-P7", 3, null));

        ArgumentCaptor<Position> inserted = ArgumentCaptor.forClass(Position.class);
        verify(positionMapper).insert(inserted.capture());
        assertEquals("P", inserted.getValue().getSequence());
        assertEquals("P3-P7", inserted.getValue().getLevelRange());
        verify(versionService).lockAndIncrement(9001L);
    }

    @Test
    void rejectsMismatchedLevelRange() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.create(new CreatePositionRequest("Java工程师", "P", null, null,
                        "M1-M3", 3, null)));
        assertEquals(OrganizationErrorCode.POSITION_LEVEL_RANGE_INVALID, exception.getCode());
        verify(positionMapper, never()).insert(any(Position.class));
    }

    @Test
    void preventsDeletingReferencedPosition() {
        Position position = position(10L, null);
        when(positionMapper.selectById(10L)).thenReturn(position);
        when(employeeGateway.countActivePositionReferences(10L)).thenReturn(3L);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.delete(10L));

        assertEquals(OrganizationErrorCode.POSITION_REFERENCED, exception.getCode());
        verify(positionMapper, never()).deleteById(10L);
    }

    @Test
    void rejectsParentPositionCycle() {
        Position current = position(10L, null);
        Position parent = position(20L, 10L);
        when(positionMapper.selectById(10L)).thenReturn(current);
        when(positionMapper.selectById(20L)).thenReturn(parent);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.update(10L, new UpdatePositionRequest(null, null, null, 20L,
                        null, null, null)));

        assertEquals(OrganizationErrorCode.POSITION_PARENT_INVALID, exception.getCode());
        verify(positionMapper, never()).updateById(any(Position.class));
    }

    private Position position(long id, Long parentId) {
        Position position = new Position();
        position.setId(id);
        position.setName("职位" + id);
        position.setSequence("P");
        position.setLevelRange("P1-P5");
        position.setDefaultProbation(3);
        position.setParentPositionId(parentId);
        return position;
    }
}
