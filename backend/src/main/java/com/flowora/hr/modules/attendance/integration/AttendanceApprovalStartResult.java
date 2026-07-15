package com.flowora.hr.modules.attendance.integration;

public record AttendanceApprovalStartResult(Long processInstanceId, String status, Integer version) {
}
