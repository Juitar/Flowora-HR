package com.flowora.hr.modules.employee.integration;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.entity.EmployeeChangeLog;
import com.flowora.hr.modules.employee.entity.EmployeeCommandRecord;
import com.flowora.hr.modules.employee.entity.EmployeeWorkHistory;
import com.flowora.hr.modules.employee.entity.EmployeeWorkInfo;
import com.flowora.hr.modules.employee.mapper.EmployeeChangeLogMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeCommandRecordMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeWorkHistoryMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeWorkInfoMapper;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeOrganizationGatewayImplTest {
    @Mock private EmployeeQueryService queryService;
    @Mock private EmployeeMapper employeeMapper;
    @Mock private EmployeeWorkInfoMapper workMapper;
    @Mock private EmployeeWorkHistoryMapper workHistoryMapper;
    @Mock private EmployeeChangeLogMapper changeLogMapper;
    @Mock private EmployeeCommandRecordMapper commandRecordMapper;

    private EmployeeOrganizationGatewayImpl gateway;

    @BeforeEach
    void setUp() {
        gateway = new EmployeeOrganizationGatewayImpl(queryService, employeeMapper, workMapper,
                workHistoryMapper, changeLogMapper, commandRecordMapper, new ObjectMapper());
    }

    @Test
    void reassignsWorkInfoAndWritesEmployeeOwnedHistoryAndAudit() {
        EmployeeWorkInfo work = workInfo(101L, 10L, 20L);
        when(commandRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(workMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(work));
        when(workMapper.updateById(work)).thenReturn(1);
        when(workMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        int migrated = gateway.reassignDepartmentForMerge(10L, 11L, List.of(101L),
                LocalDateTime.of(2026, 7, 15, 9, 0), "merge-1");

        assertEquals(1, migrated);
        assertEquals(11L, work.getDepartmentId());
        ArgumentCaptor<EmployeeWorkHistory> history = ArgumentCaptor.forClass(EmployeeWorkHistory.class);
        verify(workHistoryMapper).insert(history.capture());
        assertEquals(10L, history.getValue().getOldDeptId());
        assertEquals(11L, history.getValue().getNewDeptId());
        assertEquals("DEPARTMENT_MERGE", history.getValue().getChangeType());
        ArgumentCaptor<EmployeeChangeLog> audit = ArgumentCaptor.forClass(EmployeeChangeLog.class);
        verify(changeLogMapper).insert(audit.capture());
        assertEquals("10", audit.getValue().getOldValue());
        assertEquals("11", audit.getValue().getNewValue());
        verify(commandRecordMapper).insert(any(EmployeeCommandRecord.class));
    }

    @Test
    void reassignsSelectedTargetPositionAndRecordsPositionHistory() {
        EmployeeWorkInfo work = workInfo(101L, 10L, 20L);
        when(commandRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(workMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(work));
        when(workMapper.updateById(work)).thenReturn(1);
        when(workMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        gateway.reassignDepartmentForMerge(10L, 11L, Map.of(101L, 30L),
                LocalDateTime.of(2026, 7, 15, 9, 0), "merge-with-position");

        assertEquals(11L, work.getDepartmentId());
        assertEquals(30L, work.getPositionId());
        ArgumentCaptor<EmployeeWorkHistory> history = ArgumentCaptor.forClass(EmployeeWorkHistory.class);
        verify(workHistoryMapper).insert(history.capture());
        assertEquals(20L, history.getValue().getOldPositionId());
        assertEquals(30L, history.getValue().getNewPositionId());
        verify(changeLogMapper, org.mockito.Mockito.times(2)).insert(any(EmployeeChangeLog.class));
    }

    @Test
    void replaysStoredMergeResultWithoutWritingAgain() {
        EmployeeCommandRecord replay = new EmployeeCommandRecord();
        replay.setStatus("SUCCESS");
        replay.setResultJson("{\"migrated\":2,\"sourceDepartmentId\":10,\"targetDepartmentId\":11,\"employeeIds\":[101,102]}");
        when(commandRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(replay);
        when(workMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(2L);

        int migrated = gateway.reassignDepartmentForMerge(10L, 11L, List.of(101L, 102L),
                LocalDateTime.now(), "merge-1");

        assertEquals(2, migrated);
        verify(workMapper, never()).selectList(any(LambdaQueryWrapper.class));
        verify(workMapper, never()).updateById(any(EmployeeWorkInfo.class));
        verify(workHistoryMapper, never()).insert(any(EmployeeWorkHistory.class));
        verify(changeLogMapper, never()).insert(any(EmployeeChangeLog.class));
    }

    @Test
    void rejectsMergeWhenAnyEmployeeHasAlreadyLeftSourceDepartment() {
        when(commandRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(workMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(workInfo(101L, 10L, 20L)));

        assertThrows(BusinessException.class, () -> gateway.reassignDepartmentForMerge(10L, 11L,
                List.of(101L, 102L), LocalDateTime.now(), "merge-1"));

        verify(workMapper, never()).updateById(any(EmployeeWorkInfo.class));
        verify(commandRecordMapper, never()).insert(any(EmployeeCommandRecord.class));
    }

    @Test
    void rejectsReplayWhenCurrentEmployeeOwnershipNoLongerMatchesStoredMerge() {
        EmployeeCommandRecord replay = new EmployeeCommandRecord();
        replay.setStatus("SUCCESS");
        replay.setResultJson("{\"migrated\":1,\"sourceDepartmentId\":10,\"targetDepartmentId\":11,\"employeeIds\":[101]}");
        when(commandRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(replay);
        when(workMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        assertThrows(BusinessException.class, () -> gateway.reassignDepartmentForMerge(10L, 11L,
                List.of(101L), LocalDateTime.now(), "merge-1"));

        verify(workMapper, never()).updateById(any(EmployeeWorkInfo.class));
    }

    private EmployeeWorkInfo workInfo(Long employeeId, Long departmentId, Long positionId) {
        EmployeeWorkInfo value = new EmployeeWorkInfo();
        value.setEmployeeId(employeeId);
        value.setDepartmentId(departmentId);
        value.setPositionId(positionId);
        value.setJobLevel("P5");
        value.setDirectReportId(99L);
        return value;
    }
}
