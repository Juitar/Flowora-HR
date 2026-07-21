package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.process.entity.ProcessOutboxEvent;
import com.flowora.hr.modules.process.mapper.ProcessOutboxEventMapper;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import com.flowora.hr.modules.process.model.ProcessOutboxStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProcessOutboxManagementServiceImplTests {
    @Test
    void listsOperationalMetadataWithoutPayloadOrLeaseToken() {
        ProcessOutboxEventMapper mapper = mock(ProcessOutboxEventMapper.class);
        ProcessOutboxManagementServiceImpl service = new ProcessOutboxManagementServiceImpl(mapper);
        ProcessOutboxEvent event = event("DEAD");
        event.setPayloadJson("{\"private\":true}");
        event.setLockToken("must-not-leak");
        when(mapper.selectPage("DEAD", "PROCESS_TASK_URGED", 0, 20)).thenReturn(List.of(event));
        when(mapper.countPage("DEAD", "PROCESS_TASK_URGED")).thenReturn(1L);

        var page = service.list(1, 20, ProcessOutboxStatus.DEAD, " PROCESS_TASK_URGED ");

        assertThat(page.total()).isEqualTo(1);
        assertThat(page.records()).singleElement().satisfies(view -> {
            assertThat(view.eventId()).isEqualTo("event-1");
            assertThat(view.status()).isEqualTo("DEAD");
            assertThat(view.errorType()).isEqualTo("IOException");
        });
    }

    @Test
    void manuallyRetriesFailedEventAndRecordsOperator() {
        ProcessOutboxEventMapper mapper = mock(ProcessOutboxEventMapper.class);
        ProcessOutboxManagementServiceImpl service = new ProcessOutboxManagementServiceImpl(mapper);
        ProcessOutboxEvent event = event("FAILED");
        when(mapper.manualRetry(eq(1L), eq(99L), any(LocalDateTime.class))).thenAnswer(invocation -> {
            event.setStatus("PENDING");
            event.setRetryCount(0);
            event.setManualRetryCount(2);
            event.setLastManualRetryBy(99L);
            event.setLastManualRetryAt(invocation.getArgument(2));
            return 1;
        });
        when(mapper.selectById(1L)).thenReturn(event);

        var view = service.retry(1L, principal());

        assertThat(view.status()).isEqualTo("PENDING");
        assertThat(view.retryCount()).isZero();
        assertThat(view.manualRetryCount()).isEqualTo(2);
        assertThat(view.lastManualRetryBy()).isEqualTo("99");
        verify(mapper).manualRetry(eq(1L), eq(99L), any(LocalDateTime.class));
    }

    @Test
    void reportsMissingEventAndNonRetryableStateSeparately() {
        ProcessOutboxEventMapper mapper = mock(ProcessOutboxEventMapper.class);
        ProcessOutboxManagementServiceImpl service = new ProcessOutboxManagementServiceImpl(mapper);
        when(mapper.manualRetry(eq(1L), eq(99L), any(LocalDateTime.class))).thenReturn(0);
        when(mapper.selectById(1L)).thenReturn(null);

        assertThatThrownBy(() -> service.retry(1L, principal()))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo(ProcessErrorCode.OUTBOX_EVENT_NOT_FOUND));

        when(mapper.selectById(1L)).thenReturn(event("PUBLISHED"));
        assertThatThrownBy(() -> service.retry(1L, principal()))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo(ProcessErrorCode.OUTBOX_RETRY_CONFLICT));
    }

    @Test
    void rejectsOverlongEventTypeFilter() {
        ProcessOutboxEventMapper mapper = mock(ProcessOutboxEventMapper.class);
        ProcessOutboxManagementServiceImpl service = new ProcessOutboxManagementServiceImpl(mapper);

        assertThatThrownBy(() -> service.list(1, 20, null, "x".repeat(65)))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo(ProcessErrorCode.OUTBOX_FILTER_INVALID));
    }

    private AuthPrincipal principal() {
        return new AuthPrincipal(99L, null, "admin", "系统管理员", 1,
                List.of("SYSTEM_ADMIN"), Set.of("process:outbox:manage"));
    }

    private ProcessOutboxEvent event(String status) {
        ProcessOutboxEvent event = new ProcessOutboxEvent();
        event.setId(1L);
        event.setEventId("event-1");
        event.setAggregateType("PROCESS_TASK");
        event.setAggregateId(20L);
        event.setEventType("PROCESS_TASK_URGED");
        event.setStatus(status);
        event.setRetryCount(3);
        event.setErrorMessage("IOException");
        event.setManualRetryCount(1);
        event.setCreateTime(LocalDateTime.of(2026, 7, 15, 15, 0));
        event.setUpdateTime(LocalDateTime.of(2026, 7, 15, 15, 10));
        return event;
    }
}
