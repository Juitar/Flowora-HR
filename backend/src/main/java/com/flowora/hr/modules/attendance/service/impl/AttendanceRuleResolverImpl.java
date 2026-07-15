package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.AttendanceGroup;
import com.flowora.hr.modules.attendance.entity.AttendanceGroupMember;
import com.flowora.hr.modules.attendance.entity.EmployeeShiftCalendar;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMapper;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMemberMapper;
import com.flowora.hr.modules.attendance.mapper.EmployeeShiftCalendarMapper;
import com.flowora.hr.modules.attendance.service.AttendanceRuleResolver;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class AttendanceRuleResolverImpl implements AttendanceRuleResolver {
    private final EmployeeShiftCalendarMapper shiftMapper;
    private final AttendanceGroupMemberMapper memberMapper;
    private final AttendanceGroupMapper groupMapper;

    public AttendanceRuleResolverImpl(EmployeeShiftCalendarMapper shiftMapper,
                                      AttendanceGroupMemberMapper memberMapper,
                                      AttendanceGroupMapper groupMapper) {
        this.shiftMapper = shiftMapper;
        this.memberMapper = memberMapper;
        this.groupMapper = groupMapper;
    }

    @Override
    public AttendanceRule resolve(Long employeeId, LocalDate workDate) {
        EmployeeShiftCalendar shift = shiftMapper.selectOne(new LambdaQueryWrapper<EmployeeShiftCalendar>()
                .eq(EmployeeShiftCalendar::getEmployeeId, employeeId)
                .eq(EmployeeShiftCalendar::getShiftDate, workDate)
                .eq(EmployeeShiftCalendar::getStatus, "SCHEDULED"));
        if (shift != null) {
            AttendanceGroup group = requireEnabledGroup(shift.getAttendanceGroupId());
            return new AttendanceRule(group.getId(), shift.getShiftType(), shift.getOnDutyTime(), shift.getOffDutyTime(),
                    group.getCheckinStartTime(), group.getCheckoutEndTime(),
                    group.getFlexibleMinutes(), group.getLateThresholdMinutes(), group.getEarlyLeaveThresholdMinutes(),
                    Boolean.TRUE.equals(group.getNeedGps()));
        }
        List<AttendanceGroupMember> members = memberMapper.selectList(new LambdaQueryWrapper<AttendanceGroupMember>()
                .eq(AttendanceGroupMember::getEmployeeId, employeeId)
                .le(AttendanceGroupMember::getEffectiveStartDate, workDate)
                .and(wrapper -> wrapper.isNull(AttendanceGroupMember::getEffectiveEndDate)
                        .or().ge(AttendanceGroupMember::getEffectiveEndDate, workDate)));
        if (members.size() != 1) {
            throw new BusinessException(members.isEmpty() ? 2_07_001 : 2_07_003,
                    members.isEmpty() ? "员工未归属有效考勤组" : "员工命中多个有效考勤组");
        }
        AttendanceGroup group = requireEnabledGroup(members.getFirst().getGroupId());
        return new AttendanceRule(group.getId(), group.getWorkType(), group.getWorkStartTime(), group.getWorkEndTime(),
                group.getCheckinStartTime(), group.getCheckoutEndTime(),
                group.getFlexibleMinutes(), group.getLateThresholdMinutes(), group.getEarlyLeaveThresholdMinutes(),
                Boolean.TRUE.equals(group.getNeedGps()));
    }

    private AttendanceGroup requireEnabledGroup(Long groupId) {
        AttendanceGroup group = groupMapper.selectById(groupId);
        if (group == null || !"ENABLED".equals(group.getStatus())) {
            throw new BusinessException(2_07_001, "考勤组不存在或未启用");
        }
        return group;
    }
}
