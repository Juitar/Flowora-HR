package com.flowora.hr.modules.salary.integration;

import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import com.flowora.hr.modules.salary.event.SalaryApprovalCompletedEvent;
import com.flowora.hr.modules.salary.service.SalaryApprovalEventConsumer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ProcessSalaryCompletionEventAdapterTests {
    @Test
    void mapsStandardProcessEventToSalaryConsumer() {
        SalaryApprovalEventConsumer consumer = mock(SalaryApprovalEventConsumer.class);
        ProcessSalaryCompletionEventAdapter adapter = new ProcessSalaryCompletionEventAdapter(consumer);
        LocalDateTime occurredAt = LocalDateTime.of(2026, 7, 16, 9, 0);

        adapter.consume(new ProcessCallbackCompletedEvent("event-1", 1, "flowora-process", 8L,
                "SALARY_BATCH_APPROVAL", "SALARY", 9L, "SAL-1", "TERMINATED",
                "salaryBatchCallback", "批次终止", occurredAt));

        ArgumentCaptor<SalaryApprovalCompletedEvent> captured =
                ArgumentCaptor.forClass(SalaryApprovalCompletedEvent.class);
        verify(consumer).consume(captured.capture());
        assertThat(captured.getValue().getBatchId()).isEqualTo(9L);
        assertThat(captured.getValue().getResult()).isEqualTo("TERMINATED");
        assertThat(captured.getValue().getReason()).isEqualTo("批次终止");
    }
}
