package com.flowora.hr.modules.attendance.integration;

import com.flowora.hr.modules.attendance.event.AttendanceApprovalCompletedEvent;
import com.flowora.hr.modules.attendance.service.AttendanceApprovalEventConsumer;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ProcessAttendanceCompletionEventAdapterTests {
    @Test
    void mapsStandardProcessEventToAttendanceConsumer() {
        AttendanceApprovalEventConsumer consumer = mock(AttendanceApprovalEventConsumer.class);
        ProcessAttendanceCompletionEventAdapter adapter = new ProcessAttendanceCompletionEventAdapter(consumer);
        LocalDateTime occurredAt = LocalDateTime.of(2026, 7, 16, 9, 0);

        adapter.consume(new ProcessCallbackCompletedEvent("event-1", 1, "flowora-process", 8L,
                "LEAVE_APPROVAL", "ATTENDANCE", 9L, "LEAVE-1", "APPROVED",
                "attendanceLeaveCallback", "同意请假", occurredAt));

        ArgumentCaptor<AttendanceApprovalCompletedEvent> captured =
                ArgumentCaptor.forClass(AttendanceApprovalCompletedEvent.class);
        verify(consumer).consume(captured.capture());
        assertThat(captured.getValue().businessId()).isEqualTo(9L);
        assertThat(captured.getValue().occurredAt()).isEqualTo(occurredAt);
    }
}
