package com.flowora.hr.modules.process.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.attendance.integration.ProcessAttendanceCompletionEventAdapter;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import com.flowora.hr.modules.salary.integration.ProcessSalaryCompletionEventAdapter;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ProcessCallbackEventDispatcherTests {
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
    private final ProcessAttendanceCompletionEventAdapter attendance =
            mock(ProcessAttendanceCompletionEventAdapter.class);
    private final ProcessSalaryCompletionEventAdapter salary =
            mock(ProcessSalaryCompletionEventAdapter.class);
    private final ProcessCallbackEventDispatcher dispatcher =
            new ProcessCallbackEventDispatcher(objectMapper, attendance, salary);

    @Test
    void routesAttendanceEnvelopeToAttendanceAdapter() throws Exception {
        ProcessCallbackCompletedEvent event = event("ATTENDANCE", "LEAVE_APPROVAL",
                "attendanceLeaveCallback");

        dispatcher.dispatch(objectMapper.writeValueAsString(event));

        verify(attendance).consume(event);
        verifyNoInteractions(salary);
    }

    @Test
    void routesSalaryEnvelopeToSalaryAdapter() throws Exception {
        ProcessCallbackCompletedEvent event = event("SALARY", "SALARY_BATCH_APPROVAL",
                "salaryBatchCallback");

        dispatcher.dispatch(objectMapper.writeValueAsString(event));

        verify(salary).consume(event);
        verifyNoInteractions(attendance);
    }

    @Test
    void rejectsUnsupportedBusinessModule() throws Exception {
        ProcessCallbackCompletedEvent event = event("EMP_FLOW", "TRANSFER_APPROVAL",
                "empFlowApprovalCallback");

        assertThatThrownBy(() -> dispatcher.dispatch(objectMapper.writeValueAsString(event)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("业务模块不支持");
        verifyNoInteractions(attendance, salary);
    }

    private ProcessCallbackCompletedEvent event(String module, String type, String callbackKey) {
        return new ProcessCallbackCompletedEvent("event-1", 1, "approval-center", 10L,
                type, module, 20L, "BIZ-20", "APPROVED", callbackKey,
                "已确认", LocalDateTime.of(2026, 7, 16, 10, 0));
    }
}
