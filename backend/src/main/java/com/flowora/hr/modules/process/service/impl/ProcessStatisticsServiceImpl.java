package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.process.mapper.ProcessInstanceMapper;
import com.flowora.hr.modules.process.mapper.ProcessStatisticsAggregateRow;
import com.flowora.hr.modules.process.mapper.ProcessStatisticsCategoryRow;
import com.flowora.hr.modules.process.mapper.ProcessStatisticsTrendRow;
import com.flowora.hr.modules.process.mapper.ProcessTaskMapper;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import com.flowora.hr.modules.process.service.ProcessStatisticsService;
import com.flowora.hr.modules.process.vo.ProcessCategoryCountVO;
import com.flowora.hr.modules.process.vo.ProcessStatisticsSummaryVO;
import com.flowora.hr.modules.process.vo.ProcessStatisticsTrendVO;
import com.flowora.hr.modules.process.vo.ProcessStatusCountVO;
import com.flowora.hr.modules.process.vo.ProcessTrendPointVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ProcessStatisticsServiceImpl implements ProcessStatisticsService {
    private static final int MIN_PERIOD_DAYS = 1;
    private static final int MAX_PERIOD_DAYS = 366;

    private final ProcessInstanceMapper instanceMapper;
    private final ProcessTaskMapper taskMapper;
    private final Clock clock;

    @Autowired
    public ProcessStatisticsServiceImpl(ProcessInstanceMapper instanceMapper,
                                        ProcessTaskMapper taskMapper) {
        this(instanceMapper, taskMapper, Clock.systemDefaultZone());
    }

    ProcessStatisticsServiceImpl(ProcessInstanceMapper instanceMapper,
                                 ProcessTaskMapper taskMapper,
                                 Clock clock) {
        this.instanceMapper = instanceMapper;
        this.taskMapper = taskMapper;
        this.clock = clock;
    }

    @Override
    public ProcessStatisticsSummaryVO summary(int days, AuthPrincipal principal) {
        StatisticsRange range = range(days);
        ProcessStatisticsAggregateRow submitted = instanceMapper.summarizeMySubmitted(
                principal.userId(), range.startAt(), range.endAt());
        ProcessStatisticsAggregateRow handled = taskMapper.summarizeMyHandled(
                principal.userId(), range.startAt(), range.endAt());

        return new ProcessStatisticsSummaryVO(
                days,
                range.fromDate(),
                range.toDate(),
                taskMapper.countPending(principal.userId(), null, null, null, null),
                handled.getTotal(),
                submitted.getTotal(),
                instanceMapper.countMyCompletedInRange(principal.userId(), range.startAt(), range.endAt()),
                List.of(
                        new ProcessStatusCountVO("APPROVED", handled.getApprovedCount()),
                        new ProcessStatusCountVO("REJECTED", handled.getRejectedCount()),
                        new ProcessStatusCountVO("CANCELLED", handled.getCancelledCount())
                ),
                List.of(
                        new ProcessStatusCountVO("RUNNING", submitted.getRunningCount()),
                        new ProcessStatusCountVO("APPROVED", submitted.getApprovedCount()),
                        new ProcessStatusCountVO("REJECTED", submitted.getRejectedCount()),
                        new ProcessStatusCountVO("CANCELLED", submitted.getCancelledCount()),
                        new ProcessStatusCountVO("TERMINATED", submitted.getTerminatedCount())
                ),
                categories(taskMapper.countMyPendingByProcessType(principal.userId())),
                categories(instanceMapper.countMySubmittedByProcessType(
                        principal.userId(), range.startAt(), range.endAt()))
        );
    }

    @Override
    public ProcessStatisticsTrendVO trend(int days, AuthPrincipal principal) {
        StatisticsRange range = range(days);
        Map<LocalDate, MutableTrendPoint> points = new LinkedHashMap<>();
        for (LocalDate date = range.fromDate(); !date.isAfter(range.toDate()); date = date.plusDays(1)) {
            points.put(date, new MutableTrendPoint());
        }
        instanceMapper.trendMySubmitted(principal.userId(), range.startAt(), range.endAt())
                .forEach(row -> points.get(row.getStatisticDate()).submittedInstances = row.getSubmittedInstances());
        taskMapper.trendMyHandled(principal.userId(), range.startAt(), range.endAt())
                .forEach(row -> mergeHandled(points.get(row.getStatisticDate()), row));

        List<ProcessTrendPointVO> result = points.entrySet().stream()
                .map(entry -> entry.getValue().toView(entry.getKey()))
                .toList();
        return new ProcessStatisticsTrendVO(days, range.fromDate(), range.toDate(), result);
    }

    private StatisticsRange range(int days) {
        if (days < MIN_PERIOD_DAYS || days > MAX_PERIOD_DAYS) {
            throw new BusinessException(ProcessErrorCode.STATISTICS_RANGE_INVALID,
                    "统计周期必须在 1 到 366 天之间", HttpStatus.BAD_REQUEST);
        }
        LocalDate toDate = LocalDate.now(clock);
        LocalDate fromDate = toDate.minusDays(days - 1L);
        return new StatisticsRange(fromDate, toDate, fromDate.atStartOfDay(), toDate.plusDays(1).atStartOfDay());
    }

    private List<ProcessCategoryCountVO> categories(List<ProcessStatisticsCategoryRow> rows) {
        return rows.stream()
                .map(row -> new ProcessCategoryCountVO(row.getProcessType(), row.getTotal()))
                .toList();
    }

    private void mergeHandled(MutableTrendPoint point, ProcessStatisticsTrendRow row) {
        point.handledTasks = row.getHandledTasks();
        point.approvedTasks = row.getApprovedTasks();
        point.rejectedTasks = row.getRejectedTasks();
        point.cancelledTasks = row.getCancelledTasks();
    }

    private record StatisticsRange(LocalDate fromDate, LocalDate toDate,
                                   LocalDateTime startAt, LocalDateTime endAt) {
    }

    private static final class MutableTrendPoint {
        private long submittedInstances;
        private long handledTasks;
        private long approvedTasks;
        private long rejectedTasks;
        private long cancelledTasks;

        private ProcessTrendPointVO toView(LocalDate date) {
            return new ProcessTrendPointVO(date, submittedInstances, handledTasks,
                    approvedTasks, rejectedTasks, cancelledTasks);
        }
    }
}
