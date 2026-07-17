package com.flowora.hr.modules.attendance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.AttendanceGroupCommand;
import com.flowora.hr.modules.attendance.entity.AttendanceGroup;
import com.flowora.hr.modules.attendance.entity.AttendanceGroupMember;
import com.flowora.hr.modules.attendance.entity.AttendanceGroupScope;
import com.flowora.hr.modules.attendance.integration.AttendanceGroupMemberResolver;
import com.flowora.hr.modules.attendance.integration.ResolvedAttendanceGroupMember;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMapper;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMemberMapper;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupPointMapper;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupScopeMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceGroupServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceGroupServiceTests {
    @Test
    void disabledGroupDoesNotOccupyScopeOrMemberAssignment() {
        Fixture fixture = fixture("DISABLED");

        assertDoesNotThrow(() -> fixture.service.update(10L, command(), 7L));
        verify(fixture.members, times(2)).delete(any(LambdaQueryWrapper.class));
        verify(fixture.members).insert(any(AttendanceGroupMember.class));
    }

    @Test
    void disablingGroupRemovesMembersWithoutResolvingOrRecreatingThem() {
        Fixture fixture = fixture("ENABLED");
        AttendanceGroupCommand disabled = command();
        disabled.setStatus("DISABLED");

        assertDoesNotThrow(() -> fixture.service.update(10L, disabled, 7L));

        verify(fixture.members).delete(any(LambdaQueryWrapper.class));
        verify(fixture.resolver, never()).resolve(any(), any());
        verify(fixture.members, never()).insert(any(AttendanceGroupMember.class));
    }

    @Test
    void enabledGroupStillBlocksOverlappingScope() {
        Fixture fixture = fixture("ENABLED");

        assertThrows(BusinessException.class, () -> fixture.service.update(10L, command(), 7L));
    }

    @SuppressWarnings("unchecked")
    private Fixture fixture(String otherStatus) {
        AttendanceGroupMapper groups = mock(AttendanceGroupMapper.class);
        AttendanceGroupScopeMapper scopes = mock(AttendanceGroupScopeMapper.class);
        AttendanceGroupPointMapper points = mock(AttendanceGroupPointMapper.class);
        AttendanceGroupMemberMapper members = mock(AttendanceGroupMemberMapper.class);
        AttendanceGroupMemberResolver resolver = mock(AttendanceGroupMemberResolver.class);
        ObjectProvider<AttendanceGroupMemberResolver> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(resolver);

        AttendanceGroup current = group(10L, "ENABLED");
        AttendanceGroup other = group(20L, otherStatus);
        when(groups.selectById(10L)).thenReturn(current);
        when(groups.updateById(current)).thenReturn(1);
        when(groups.selectBatchIds(any())).thenReturn(List.of(other));

        AttendanceGroupScope existingScope = new AttendanceGroupScope();
        existingScope.setGroupId(20L);
        existingScope.setScopeType("DEPARTMENT");
        existingScope.setScopeId(100L);
        existingScope.setEffectiveStartDate(LocalDate.of(2025, 1, 1));
        when(scopes.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(existingScope), List.of());
        when(points.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        AttendanceGroupMember existingMember = new AttendanceGroupMember();
        existingMember.setGroupId(20L);
        existingMember.setEmployeeId(88L);
        existingMember.setEffectiveStartDate(LocalDate.of(2025, 1, 1));
        when(members.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(existingMember));
        when(resolver.resolve(any(), any())).thenReturn(List.of(
                new ResolvedAttendanceGroupMember(88L, LocalDate.of(2026, 7, 17),
                        LocalDate.of(2026, 7, 25))));

        return new Fixture(new AttendanceGroupServiceImpl(groups, scopes, points, members,
                new AttendanceGroupRuleValidator(), provider), members, resolver);
    }

    private AttendanceGroup group(long id, String status) {
        AttendanceGroup group = new AttendanceGroup();
        group.setId(id);
        group.setGroupName("测试考勤组");
        group.setStatus(status);
        group.setWorkType("FIXED");
        group.setNeedGps(false);
        return group;
    }

    private AttendanceGroupCommand command() {
        AttendanceGroupCommand command = new AttendanceGroupCommand();
        command.setGroupName("新考勤组");
        command.setWorkType("FIXED");
        command.setWorkStartTime(LocalTime.of(9, 0));
        command.setWorkEndTime(LocalTime.of(18, 0));
        command.setCheckinStartTime(LocalTime.of(8, 40));
        command.setCheckoutEndTime(LocalTime.of(18, 15));
        command.setFlexibleMinutes(0);
        command.setLateThresholdMinutes(15);
        command.setEarlyLeaveThresholdMinutes(15);
        command.setNeedGps(false);
        command.setStatus("ENABLED");
        command.setPoints(List.of());
        AttendanceGroupCommand.Scope scope = new AttendanceGroupCommand.Scope();
        scope.setScopeType("DEPARTMENT");
        scope.setScopeId(100L);
        scope.setEffectiveStartDate(LocalDate.of(2026, 7, 17));
        scope.setEffectiveEndDate(LocalDate.of(2026, 7, 25));
        command.setScopes(List.of(scope));
        return command;
    }

    private record Fixture(AttendanceGroupServiceImpl service, AttendanceGroupMemberMapper members,
                           AttendanceGroupMemberResolver resolver) {
    }
}
