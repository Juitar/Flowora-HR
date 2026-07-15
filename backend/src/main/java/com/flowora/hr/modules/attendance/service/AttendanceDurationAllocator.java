package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

@Component
public class AttendanceDurationAllocator {
    private static final BigDecimal DAILY_HOURS = new BigDecimal("8.00");

    public Map<LocalDate, BigDecimal> allocateLeave(LocalDateTime startTime, LocalDateTime endTime,
                                                    BigDecimal durationHours,
                                                    Predicate<LocalDate> isWorkday) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)
                || durationHours == null || durationHours.signum() <= 0 || isWorkday == null) {
            throw new BusinessException(2_07_005, "请假时长分摊参数不合法");
        }
        Map<LocalDate, BigDecimal> result = new LinkedHashMap<>();
        BigDecimal remaining = durationHours;
        LocalDate date = startTime.toLocalDate();
        LocalDate endDate = endTime.toLocalDate();
        while (!date.isAfter(endDate) && remaining.signum() > 0) {
            if (isWorkday.test(date)) {
                BigDecimal allocated = remaining.min(DAILY_HOURS);
                result.put(date, allocated);
                remaining = remaining.subtract(allocated);
            }
            date = date.plusDays(1);
        }
        if (remaining.signum() > 0) {
            throw new BusinessException(2_07_005, "请假时长超过起止区间内可分配的工作日时长");
        }
        return Map.copyOf(result);
    }

    /**
     * 按申请在各自然日实际覆盖的秒数分摊审批时长。使用 0.01 小时整数单位分配，
     * 最后一天承接余数，确保跨日、跨月汇总后仍严格等于审批单 duration_hours。
     */
    public Map<LocalDate, BigDecimal> allocateElapsed(LocalDateTime startTime, LocalDateTime endTime,
                                                      BigDecimal durationHours) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)
                || durationHours == null || durationHours.signum() <= 0) {
            throw new BusinessException(2_07_005, "时长分摊参数不合法");
        }
        BigDecimal normalized;
        try {
            normalized = durationHours.setScale(2);
        } catch (ArithmeticException exception) {
            throw new BusinessException(2_07_005, "审批时长最多保留两位小数");
        }
        long totalUnits = normalized.movePointRight(2).longValueExact();
        List<DateSeconds> segments = new ArrayList<>();
        LocalDate date = startTime.toLocalDate();
        while (!date.isAfter(endTime.toLocalDate())) {
            LocalDateTime segmentStart = startTime.isAfter(date.atStartOfDay())
                    ? startTime : date.atStartOfDay();
            LocalDateTime nextDay = date.plusDays(1).atStartOfDay();
            LocalDateTime segmentEnd = endTime.isBefore(nextDay) ? endTime : nextDay;
            long seconds = ChronoUnit.SECONDS.between(segmentStart, segmentEnd);
            if (seconds > 0) {
                segments.add(new DateSeconds(date, seconds));
            }
            date = date.plusDays(1);
        }
        long totalSeconds = segments.stream().mapToLong(DateSeconds::seconds).sum();
        if (totalSeconds <= 0) {
            throw new BusinessException(2_07_005, "申请起止区间没有可分摊时长");
        }
        Map<LocalDate, BigDecimal> result = new LinkedHashMap<>();
        long allocatedUnits = 0;
        for (int index = 0; index < segments.size(); index++) {
            DateSeconds segment = segments.get(index);
            long units = index == segments.size() - 1
                    ? totalUnits - allocatedUnits
                    : Math.multiplyExact(totalUnits, segment.seconds()) / totalSeconds;
            allocatedUnits += units;
            result.put(segment.date(), BigDecimal.valueOf(units, 2));
        }
        return Map.copyOf(result);
    }

    private record DateSeconds(LocalDate date, long seconds) {
    }
}
