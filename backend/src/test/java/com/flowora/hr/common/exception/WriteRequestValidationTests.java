package com.flowora.hr.common.exception;

import com.flowora.hr.modules.attendance.controller.AttendanceController;
import com.flowora.hr.modules.attendance.dto.LeaveApplicationCommand;
import com.flowora.hr.modules.report.controller.ReportController;
import com.flowora.hr.modules.salary.controller.SalaryController;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;

class WriteRequestValidationTests {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejectsIncompleteAttendanceWriteRequests() {
        assertFalse(validator.validate(new LeaveApplicationCommand(null, null, null, null,
                " ", null, " ")).isEmpty());
        assertFalse(validator.validate(new AttendanceController.EmployeeShiftRequest(null, null, null,
                "", null, null, "", null)).isEmpty());
    }

    @Test
    void rejectsIncompleteSalaryWriteRequests() {
        assertFalse(validator.validate(new SalaryController.CreateSalaryBatchRequest("2026-13", "", "",
                "", List.of(), "")).isEmpty());
        assertFalse(validator.validate(new SalaryController.CalculateRequest(null, null, "")).isEmpty());
    }

    @Test
    void rejectsIncompleteReportWriteRequests() {
        assertFalse(validator.validate(new ReportController.CreateReportExportRequest("", "", Map.of()))
                .isEmpty());
        assertFalse(validator.validate(new ReportController.IgnoreIssueRequest(" ")).isEmpty());
    }
}
