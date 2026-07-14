package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.AttendanceGroupCommand;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class AttendanceGroupRuleValidator {
    private static final Set<String> WORK_TYPES = Set.of("FIXED", "FLEXIBLE", "FIELD");
    private static final Set<String> GROUP_STATUS = Set.of("ENABLED", "DISABLED");
    private static final Set<String> SCOPE_TYPES = Set.of("DEPARTMENT", "POSITION", "EMPLOYEE");
    private static final Set<String> POINT_STATUS = Set.of("ENABLED", "DISABLED");

    public void validate(AttendanceGroupCommand command) {
        if (!WORK_TYPES.contains(command.getWorkType()) || !GROUP_STATUS.contains(command.getStatus())) {
            throw invalid("考勤组类型或状态不合法");
        }
        command.getScopes().forEach(scope -> {
            if (!SCOPE_TYPES.contains(scope.getScopeType())
                    || (scope.getEffectiveEndDate() != null && scope.getEffectiveEndDate().isBefore(scope.getEffectiveStartDate()))) {
                throw invalid("考勤组适用范围不合法");
            }
        });
        List<AttendanceGroupCommand.Point> points = command.getPoints() == null ? List.of() : command.getPoints();
        if ("FIELD".equals(command.getWorkType())) {
            if (command.getWorkStartTime() != null || command.getWorkEndTime() != null
                    || command.getCheckinStartTime() != null || command.getCheckoutEndTime() != null
                    || Boolean.TRUE.equals(command.getNeedGps()) || !points.isEmpty()) {
                throw invalid("FIELD 考勤组不能配置打卡时间或 GPS");
            }
            return;
        }
        if ("FIXED".equals(command.getWorkType()) && (command.getWorkStartTime() == null || command.getWorkEndTime() == null
                || command.getCheckinStartTime() == null || command.getCheckoutEndTime() == null
                || !command.getWorkEndTime().isAfter(command.getWorkStartTime()))) {
            throw invalid("固定班次时间配置不合法");
        }
        if ("FLEXIBLE".equals(command.getWorkType()) && command.getFlexibleMinutes() == null) {
            throw invalid("自由工时必须配置弹性分钟数");
        }
        if (Boolean.TRUE.equals(command.getNeedGps())) {
            if (points.stream().noneMatch(point -> "ENABLED".equals(point.getStatus()))) {
                throw invalid("GPS 考勤组至少需要一个启用打卡点");
            }
        } else if (!points.isEmpty()) {
            throw invalid("未启用 GPS 时不能配置打卡点");
        }
        points.forEach(point -> {
            if (!POINT_STATUS.contains(point.getStatus())) {
                throw invalid("打卡点状态不合法");
            }
        });
    }

    private BusinessException invalid(String message) {
        return new BusinessException(2_07_002, message);
    }
}
