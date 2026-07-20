package com.flowora.hr.modules.attendance.integration;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.flowora.hr.modules.attendance.entity.DailySummary;
import com.flowora.hr.modules.attendance.mapper.DailySummaryMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@EnabledIfSystemProperty(named = "attendance.mysql.it", matches = "true")
class AttendanceDailySummaryMySqlIntegrationTest {
    @Autowired
    private DailySummaryMapper summaries;

    @Autowired
    private TransactionTemplate transactions;

    @Test
    void concurrentUpsertsForOneEmployeeAndDateLeaveOneDailySummary() throws Exception {
        long employeeId = Math.abs(System.nanoTime());
        LocalDate workDate = LocalDate.of(2099, 1, 1);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(() -> upsertAfterBarrier(employeeId, workDate, ready, start));
            var second = executor.submit(() -> upsertAfterBarrier(employeeId, workDate, ready, start));
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            first.get(10, TimeUnit.SECONDS);
            second.get(10, TimeUnit.SECONDS);

            List<DailySummary> rows = summaries.selectList(new LambdaQueryWrapper<DailySummary>()
                    .eq(DailySummary::getEmployeeId, employeeId)
                    .eq(DailySummary::getWorkDate, workDate));
            assertEquals(1, rows.size());
        } finally {
            executor.shutdownNow();
            summaries.delete(new LambdaQueryWrapper<DailySummary>()
                    .eq(DailySummary::getEmployeeId, employeeId)
                    .eq(DailySummary::getWorkDate, workDate));
        }
    }

    private void upsertAfterBarrier(long employeeId, LocalDate workDate, CountDownLatch ready,
                                    CountDownLatch start) {
        transactions.executeWithoutResult(status -> {
            ready.countDown();
            try {
                if (!start.await(10, TimeUnit.SECONDS)) throw new AssertionError("Concurrent writer did not start");
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new AssertionError(exception);
            }
            DailySummary summary = new DailySummary();
            summary.setId(IdWorker.getId());
            summary.setEmployeeId(employeeId);
            summary.setWorkDate(workDate);
            summary.setLateMinutes(0);
            summary.setEarlyLeaveMinutes(0);
            summary.setAbsenceHours(BigDecimal.ZERO.setScale(2));
            summary.setLeaveHours(BigDecimal.ZERO.setScale(2));
            summary.setOvertimeHours(BigDecimal.ZERO.setScale(2));
            summary.setAttendanceResult("NORMAL");
            summary.setCalcTime(LocalDateTime.now());
            summaries.upsert(summary);
        });
    }
}
