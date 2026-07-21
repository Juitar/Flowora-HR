package com.flowora.hr.modules.attendance.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.event.AttendanceApprovalCompletedEvent;
import com.flowora.hr.modules.attendance.service.AttendanceApprovalEventConsumer;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Converts the process module's standard completion envelope at the attendance boundary. */
@Component
public class ProcessAttendanceCompletionEventAdapter {
    private static final Set<String> CALLBACK_KEYS = Set.of(
            "attendanceLeaveCallback", "attendanceOvertimeCallback", "attendanceRepairCallback");
    private static final Set<String> PROCESS_TYPES = Set.of(
            "LEAVE_APPROVAL", "OVERTIME_APPROVAL", "CHECKIN_FIX_APPROVAL");

    private final AttendanceApprovalEventConsumer consumer;

    public ProcessAttendanceCompletionEventAdapter(AttendanceApprovalEventConsumer consumer) {
        this.consumer = consumer;
    }

    public void consume(ProcessCallbackCompletedEvent event) {
        validate(event);
        consumer.consume(new AttendanceApprovalCompletedEvent(event.eventId(), event.processInstanceId(),
                event.processType(), event.businessModule(), event.businessId(), event.businessCode(),
                event.result(), event.callbackKey(), event.occurredAt()));
    }

    private void validate(ProcessCallbackCompletedEvent event) {
        if (event == null || !"ATTENDANCE".equals(event.businessModule())
                || !PROCESS_TYPES.contains(event.processType()) || !CALLBACK_KEYS.contains(event.callbackKey())) {
            throw new BusinessException(2_07_001, "考勤审批完成事件不合法");
        }
    }
}
