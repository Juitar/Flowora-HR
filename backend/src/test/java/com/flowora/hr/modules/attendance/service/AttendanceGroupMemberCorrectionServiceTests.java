package com.flowora.hr.modules.attendance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.attendance.entity.AttendanceGroup;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceGroupMemberCorrectionServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceGroupMemberCorrectionServiceTests {
    @Test
    void refreshesEachEnabledGroupThroughTransactionalGroupService() {
        AttendanceGroupMapper mapper = mock(AttendanceGroupMapper.class);
        AttendanceGroupService groupService = mock(AttendanceGroupService.class);
        AttendanceGroup first = new AttendanceGroup();
        first.setId(1L);
        AttendanceGroup second = new AttendanceGroup();
        second.setId(2L);
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(first, second));

        int count = new AttendanceGroupMemberCorrectionServiceImpl(mapper, groupService)
                .refreshEnabledGroups(9L);

        assertEquals(2, count);
        verify(groupService).refreshMembers(1L, 9L);
        verify(groupService).refreshMembers(2L, 9L);
    }
}
