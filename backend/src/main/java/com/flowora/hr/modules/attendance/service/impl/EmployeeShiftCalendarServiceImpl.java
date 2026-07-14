package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.EmployeeShiftCommand;
import com.flowora.hr.modules.attendance.entity.AttendanceGroup;
import com.flowora.hr.modules.attendance.entity.AttendanceGroupMember;
import com.flowora.hr.modules.attendance.entity.EmployeeShiftCalendar;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMapper;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMemberMapper;
import com.flowora.hr.modules.attendance.mapper.EmployeeShiftCalendarMapper;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.service.AttendanceDailySummaryService;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlySummaryService;
import com.flowora.hr.modules.attendance.service.EmployeeShiftCalendarService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Set;

@Service
public class EmployeeShiftCalendarServiceImpl implements EmployeeShiftCalendarService {
    private static final Set<String> SHIFT_TYPES = Set.of("FIXED", "FLEXIBLE");
    private static final Set<String> STATUSES = Set.of("SCHEDULED", "CANCELED");

    private final EmployeeShiftCalendarMapper shiftMapper;
    private final AttendanceGroupMapper groupMapper;
    private final AttendanceGroupMemberMapper memberMapper;
    private final MonthlySummaryMapper monthlySummaryMapper;
    private final AttendanceDailySummaryService dailySummaryService;
    private final AttendanceMonthlySummaryService monthlySummaryService;

    public EmployeeShiftCalendarServiceImpl(EmployeeShiftCalendarMapper shiftMapper,
                                            AttendanceGroupMapper groupMapper,
                                            AttendanceGroupMemberMapper memberMapper,
                                            MonthlySummaryMapper monthlySummaryMapper,
                                            AttendanceDailySummaryService dailySummaryService,
                                            AttendanceMonthlySummaryService monthlySummaryService) {
        this.shiftMapper = shiftMapper;
        this.groupMapper = groupMapper;
        this.memberMapper = memberMapper;
        this.monthlySummaryMapper = monthlySummaryMapper;
        this.dailySummaryService = dailySummaryService;
        this.monthlySummaryService = monthlySummaryService;
    }

    @Override
    @Transactional
    public EmployeeShiftCalendar save(EmployeeShiftCommand command) {
        validate(command);
        String month = YearMonth.from(command.shiftDate()).toString();
        MonthlySummary monthly = monthlySummaryMapper.selectOne(new LambdaQueryWrapper<MonthlySummary>()
                .eq(MonthlySummary::getEmployeeId, command.employeeId())
                .eq(MonthlySummary::getSummaryMonth, month));
        if (monthly != null && "LOCKED".equals(monthly.getStatus())) {
            throw new BusinessException(2_07_007, "已锁定月报对应的排班不能修改");
        }
        validateGroupMembership(command);

        EmployeeShiftCalendar shift = shiftMapper.selectOne(new LambdaQueryWrapper<EmployeeShiftCalendar>()
                .eq(EmployeeShiftCalendar::getEmployeeId, command.employeeId())
                .eq(EmployeeShiftCalendar::getShiftDate, command.shiftDate()));
        if (shift == null) {
            shift = new EmployeeShiftCalendar();
            shift.setEmployeeId(command.employeeId());
            shift.setShiftDate(command.shiftDate());
            shift.setCreatorId(command.operatorId());
            shift.setCreateTime(LocalDateTime.now());
        }
        shift.setAttendanceGroupId(command.attendanceGroupId());
        shift.setShiftType(command.shiftType());
        shift.setOnDutyTime(command.onDutyTime());
        shift.setOffDutyTime(command.offDutyTime());
        shift.setStatus(command.status());
        shift.setRemark(command.remark());
        shift.setUpdaterId(command.operatorId());
        shift.setUpdateTime(LocalDateTime.now());
        if (shift.getId() == null) {
            shiftMapper.insert(shift);
        } else {
            shiftMapper.updateById(shift);
        }
        if (monthly != null) {
            dailySummaryService.recalculate(command.employeeId(), command.shiftDate());
            monthlySummaryService.generate(command.employeeId(), month);
        }
        return shift;
    }

    @Override
    @Transactional
    public EmployeeShiftCalendar update(Long shiftId, EmployeeShiftCommand command) {
        EmployeeShiftCalendar existing = shiftMapper.selectById(shiftId);
        if (existing == null || command == null || !existing.getEmployeeId().equals(command.employeeId())
                || !existing.getShiftDate().equals(command.shiftDate())) {
            throw new BusinessException(2_07_002, "单日排班不存在或不允许变更员工与日期");
        }
        return save(command);
    }

    private void validateGroupMembership(EmployeeShiftCommand command) {
        AttendanceGroup group = groupMapper.selectById(command.attendanceGroupId());
        if (group == null || !"ENABLED".equals(group.getStatus()) || "FIELD".equals(group.getWorkType())) {
            throw new BusinessException(2_07_001, "排班指定的考勤组不存在或不可用于排班");
        }
        long membership = memberMapper.selectCount(new LambdaQueryWrapper<AttendanceGroupMember>()
                .eq(AttendanceGroupMember::getGroupId, command.attendanceGroupId())
                .eq(AttendanceGroupMember::getEmployeeId, command.employeeId())
                .le(AttendanceGroupMember::getEffectiveStartDate, command.shiftDate())
                .and(wrapper -> wrapper.isNull(AttendanceGroupMember::getEffectiveEndDate)
                        .or().ge(AttendanceGroupMember::getEffectiveEndDate, command.shiftDate())));
        if (membership != 1) {
            throw new BusinessException(2_07_003, "排班日期内员工未唯一归属指定考勤组");
        }
    }

    private void validate(EmployeeShiftCommand command) {
        if (command == null || command.employeeId() == null || command.shiftDate() == null
                || command.attendanceGroupId() == null || command.operatorId() == null
                || !SHIFT_TYPES.contains(command.shiftType()) || !STATUSES.contains(command.status())
                || command.remark() != null && command.remark().length() > 500) {
            throw new BusinessException(2_07_002, "员工排班参数不合法");
        }
        if ("FIXED".equals(command.shiftType())
                && (command.onDutyTime() == null || command.offDutyTime() == null
                || !command.offDutyTime().isAfter(command.onDutyTime()))) {
            throw new BusinessException(2_07_002, "固定排班必须配置同日有效上下班时间");
        }
        if ("FLEXIBLE".equals(command.shiftType())
                && ((command.onDutyTime() == null) != (command.offDutyTime() == null)
                || command.onDutyTime() != null && !command.offDutyTime().isAfter(command.onDutyTime()))) {
            throw new BusinessException(2_07_002, "自由工时排班时间必须同时为空或为同日有效区间");
        }
    }
}
