package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.AttendanceGroupCommand;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AttendanceGroupRuleValidatorTests {
    private final AttendanceGroupRuleValidator validator = new AttendanceGroupRuleValidator();

    @Test
    void acceptsFieldGroupWithoutPunchConfiguration() {
        AttendanceGroupCommand command = baseCommand();
        command.setWorkType("FIELD");
        command.setNeedGps(false);
        command.setWorkStartTime(null);
        command.setWorkEndTime(null);
        command.setCheckinStartTime(null);
        command.setCheckoutEndTime(null);
        command.setPoints(List.of());
        assertDoesNotThrow(() -> validator.validate(command));
    }

    @Test
    void rejectsFieldGroupWithGps() {
        AttendanceGroupCommand command = baseCommand();
        command.setWorkType("FIELD");
        assertThrows(BusinessException.class, () -> validator.validate(command));
    }

    private AttendanceGroupCommand baseCommand() {
        AttendanceGroupCommand command = new AttendanceGroupCommand();
        command.setGroupName("研发组");
        command.setWorkType("FIXED");
        command.setWorkStartTime(LocalTime.of(9, 0));
        command.setWorkEndTime(LocalTime.of(18, 0));
        command.setCheckinStartTime(LocalTime.of(7, 0));
        command.setCheckoutEndTime(LocalTime.of(22, 0));
        command.setNeedGps(true);
        command.setStatus("ENABLED");
        AttendanceGroupCommand.Scope scope = new AttendanceGroupCommand.Scope();
        scope.setScopeType("DEPARTMENT");
        scope.setScopeId(1L);
        scope.setEffectiveStartDate(LocalDate.of(2026, 7, 1));
        command.setScopes(List.of(scope));
        AttendanceGroupCommand.Point point = new AttendanceGroupCommand.Point();
        point.setPointName("总部");
        point.setLongitude(java.math.BigDecimal.ONE);
        point.setLatitude(java.math.BigDecimal.ONE);
        point.setRadiusMeters(100);
        point.setStatus("ENABLED");
        command.setPoints(List.of(point));
        return command;
    }
}
