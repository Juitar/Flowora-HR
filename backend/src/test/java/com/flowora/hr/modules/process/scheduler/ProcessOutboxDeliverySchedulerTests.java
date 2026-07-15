package com.flowora.hr.modules.process.scheduler;

import com.flowora.hr.modules.process.service.ProcessOutboxDeliveryService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProcessOutboxDeliverySchedulerTests {
    @Test
    void runsOneBoundedDeliveryBatch() {
        ProcessOutboxDeliveryService service = mock(ProcessOutboxDeliveryService.class);
        ProcessOutboxDeliveryScheduler scheduler = new ProcessOutboxDeliveryScheduler(service);
        LocalDateTime deliveredAt = LocalDateTime.of(2026, 7, 15, 15, 30);
        when(service.deliverDueEvents(deliveredAt)).thenReturn(2);

        assertThat(scheduler.deliverDueEvents(deliveredAt)).isEqualTo(2);

        verify(service).deliverDueEvents(deliveredAt);
    }
}
