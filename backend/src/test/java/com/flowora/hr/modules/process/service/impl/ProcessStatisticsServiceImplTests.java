package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.process.mapper.ProcessInstanceMapper;
import com.flowora.hr.modules.process.mapper.ProcessStatisticsAggregateRow;
import com.flowora.hr.modules.process.mapper.ProcessStatisticsCategoryRow;
import com.flowora.hr.modules.process.mapper.ProcessStatisticsTrendRow;
import com.flowora.hr.modules.process.mapper.ProcessTaskMapper;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProcessStatisticsServiceImplTests {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-07-15T02:00:00Z"), ZONE);
    private static final AuthPrincipal PRINCIPAL = new AuthPrincipal(
            99L, 199L, "CDX099", "统计用户", 0, List.of("EMPLOYEE"), Set.of("process:task:list"));

    private final ProcessInstanceMapper instanceMapper = mock(ProcessInstanceMapper.class);
    private final ProcessTaskMapper taskMapper = mock(ProcessTaskMapper.class);
    private final ProcessStatisticsServiceImpl service =
            new ProcessStatisticsServiceImpl(instanceMapper, taskMapper, CLOCK);

    @Test
    void summarizesOnlyTheCurrentUsersBoundedPeriod() {
        LocalDateTime startAt = LocalDate.of(2026, 6, 16).atStartOfDay();
        LocalDateTime endAt = LocalDate.of(2026, 7, 16).atStartOfDay();
        ProcessStatisticsAggregateRow submitted = aggregate(8, 2, 4, 1, 1, 0);
        ProcessStatisticsAggregateRow handled = aggregate(6, 0, 4, 1, 1, 0);
        ProcessStatisticsCategoryRow pendingCategory = category("ATTENDANCE_CORRECTION", 2);
        ProcessStatisticsCategoryRow submittedCategory = category("LEAVE", 5);

        when(instanceMapper.summarizeMySubmitted(99L, startAt, endAt)).thenReturn(submitted);
        when(taskMapper.summarizeMyHandled(99L, startAt, endAt)).thenReturn(handled);
        when(taskMapper.countPending(99L, null, null, null, null)).thenReturn(3L);
        when(instanceMapper.countMyCompletedInRange(99L, startAt, endAt)).thenReturn(5L);
        when(taskMapper.countMyPendingByProcessType(99L)).thenReturn(List.of(pendingCategory));
        when(instanceMapper.countMySubmittedByProcessType(99L, startAt, endAt))
                .thenReturn(List.of(submittedCategory));

        var result = service.summary(30, PRINCIPAL);

        assertThat(result.fromDate()).isEqualTo("2026-06-16");
        assertThat(result.toDate()).isEqualTo("2026-07-15");
        assertThat(result.pendingTaskCount()).isEqualTo(3);
        assertThat(result.handledTaskCount()).isEqualTo(6);
        assertThat(result.submittedInstanceCount()).isEqualTo(8);
        assertThat(result.completedInstanceCount()).isEqualTo(5);
        assertThat(result.handledTaskStatusCounts())
                .extracting("status", "count")
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("APPROVED", 4L),
                        org.assertj.core.groups.Tuple.tuple("REJECTED", 1L),
                        org.assertj.core.groups.Tuple.tuple("CANCELLED", 1L));
        assertThat(result.pendingByProcessType().getFirst().processType())
                .isEqualTo("ATTENDANCE_CORRECTION");
        assertThat(result.submittedByProcessType().getFirst().count()).isEqualTo(5);
        verify(instanceMapper).summarizeMySubmitted(99L, startAt, endAt);
    }

    @Test
    void fillsMissingTrendDatesWithZeros() {
        LocalDateTime startAt = LocalDate.of(2026, 7, 13).atStartOfDay();
        LocalDateTime endAt = LocalDate.of(2026, 7, 16).atStartOfDay();
        ProcessStatisticsTrendRow submitted = trend(LocalDate.of(2026, 7, 13), 2, 0, 0, 0, 0);
        ProcessStatisticsTrendRow handled = trend(LocalDate.of(2026, 7, 15), 0, 3, 2, 1, 0);
        when(instanceMapper.trendMySubmitted(99L, startAt, endAt)).thenReturn(List.of(submitted));
        when(taskMapper.trendMyHandled(99L, startAt, endAt)).thenReturn(List.of(handled));

        var result = service.trend(3, PRINCIPAL);

        assertThat(result.points()).hasSize(3);
        assertThat(result.points().get(0).submittedInstances()).isEqualTo(2);
        assertThat(result.points().get(1).submittedInstances()).isZero();
        assertThat(result.points().get(1).handledTasks()).isZero();
        assertThat(result.points().get(2).handledTasks()).isEqualTo(3);
        assertThat(result.points().get(2).approvedTasks()).isEqualTo(2);
        assertThat(result.points().get(2).rejectedTasks()).isEqualTo(1);
    }

    @Test
    void rejectsUnboundedPeriodsBeforeQuerying() {
        assertThatThrownBy(() -> service.summary(367, PRINCIPAL))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo(ProcessErrorCode.STATISTICS_RANGE_INVALID));
    }

    @Test
    void marksTheProductionConstructorForSpringInjection() throws NoSuchMethodException {
        assertThat(ProcessStatisticsServiceImpl.class
                .getConstructor(ProcessInstanceMapper.class, ProcessTaskMapper.class)
                .getAnnotation(Autowired.class)).isNotNull();
    }

    private ProcessStatisticsAggregateRow aggregate(long total, long running, long approved,
                                                     long rejected, long cancelled, long terminated) {
        ProcessStatisticsAggregateRow row = new ProcessStatisticsAggregateRow();
        row.setTotal(total);
        row.setRunningCount(running);
        row.setApprovedCount(approved);
        row.setRejectedCount(rejected);
        row.setCancelledCount(cancelled);
        row.setTerminatedCount(terminated);
        return row;
    }

    private ProcessStatisticsCategoryRow category(String processType, long total) {
        ProcessStatisticsCategoryRow row = new ProcessStatisticsCategoryRow();
        row.setProcessType(processType);
        row.setTotal(total);
        return row;
    }

    private ProcessStatisticsTrendRow trend(LocalDate date, long submitted, long handled,
                                             long approved, long rejected, long cancelled) {
        ProcessStatisticsTrendRow row = new ProcessStatisticsTrendRow();
        row.setStatisticDate(date);
        row.setSubmittedInstances(submitted);
        row.setHandledTasks(handled);
        row.setApprovedTasks(approved);
        row.setRejectedTasks(rejected);
        row.setCancelledTasks(cancelled);
        return row;
    }
}
