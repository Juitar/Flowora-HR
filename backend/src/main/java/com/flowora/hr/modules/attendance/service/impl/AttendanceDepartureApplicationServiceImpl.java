package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.AttendanceDepartureCommand;
import com.flowora.hr.modules.attendance.dto.AttendanceDepartureResult;
import com.flowora.hr.modules.attendance.entity.AttendanceGroupMember;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMemberMapper;
import com.flowora.hr.modules.attendance.service.AttendanceDepartureApplicationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AttendanceDepartureApplicationServiceImpl implements AttendanceDepartureApplicationService {
    private final AttendanceGroupMemberMapper memberMapper;

    public AttendanceDepartureApplicationServiceImpl(AttendanceGroupMemberMapper memberMapper) {
        this.memberMapper = memberMapper;
    }

    @Override
    @Transactional
    public AttendanceDepartureResult removeFromAttendanceGroups(AttendanceDepartureCommand command) {
        validate(command);
        List<AttendanceGroupMember> memberships = memberMapper.selectList(
                new LambdaQueryWrapper<AttendanceGroupMember>()
                        .eq(AttendanceGroupMember::getEmployeeId, command.employeeId())
                        .eq(AttendanceGroupMember::getIsDeleted, 0));
        int closed = 0;
        int cancelled = 0;
        LocalDateTime now = LocalDateTime.now();
        for (AttendanceGroupMember membership : memberships) {
            if (membership.getEffectiveStartDate().isAfter(command.effectiveEndDate())) {
                membership.setIsDeleted(1);
                membership.setUpdateTime(now);
                requireUpdated(membership);
                cancelled++;
            } else if (membership.getEffectiveEndDate() == null
                    || membership.getEffectiveEndDate().isAfter(command.effectiveEndDate())) {
                membership.setEffectiveEndDate(command.effectiveEndDate());
                membership.setUpdateTime(now);
                requireUpdated(membership);
                closed++;
            }
        }
        return new AttendanceDepartureResult(command.employeeId(), closed, cancelled,
                closed == 0 && cancelled == 0);
    }

    private void requireUpdated(AttendanceGroupMember membership) {
        if (memberMapper.updateById(membership) != 1) {
            throw new BusinessException(2_07_006, "考勤组成员关系已变化，请重试");
        }
    }

    private void validate(AttendanceDepartureCommand command) {
        if (command == null || command.employeeId() == null || command.employeeId() <= 0
                || command.effectiveEndDate() == null || command.requestId() == null
                || command.requestId().isBlank() || command.requestId().length() > 64
                || !command.requestId().equals(command.requestId().trim())) {
            throw new BusinessException(2_07_006, "离职考勤命令参数不完整");
        }
    }
}
