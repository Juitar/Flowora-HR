package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.attendance.entity.AttendanceGroupMember;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMemberMapper;
import com.flowora.hr.modules.attendance.service.AttendanceDailySummaryService;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlySummaryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Component
@ConditionalOnProperty(name = "flowora.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class AttendanceSummaryScheduler {
    private static final Logger LOG = LoggerFactory.getLogger(AttendanceSummaryScheduler.class);
    private final AttendanceGroupMemberMapper memberMapper;
    private final AttendanceDailySummaryService dailyService;
    private final AttendanceMonthlySummaryService monthlyService;

    public AttendanceSummaryScheduler(AttendanceGroupMemberMapper memberMapper,
                                      AttendanceDailySummaryService dailyService,
                                      AttendanceMonthlySummaryService monthlyService) {
        this.memberMapper = memberMapper;
        this.dailyService = dailyService;
        this.monthlyService = monthlyService;
    }

    @Scheduled(cron = "${flowora.attendance.daily-summary-cron:0 10 0 * * *}",
            zone = "${flowora.scheduling.zone:Asia/Shanghai}")
    public void calculateYesterday() {
        LocalDate date = LocalDate.now().minusDays(1);
        for (Long employeeId : activeEmployees(date)) {
            try {
                dailyService.recalculate(employeeId, date);
            } catch (RuntimeException exception) {
                LOG.warn("考勤日报定时重算失败，employeeId={}, date={}, failureType={}",
                        employeeId, date, exception.getClass().getSimpleName());
            }
        }
    }

    @Scheduled(cron = "${flowora.attendance.monthly-summary-cron:0 0 1 1 * *}",
            zone = "${flowora.scheduling.zone:Asia/Shanghai}")
    public void calculatePreviousMonth() {
        YearMonth month = YearMonth.now().minusMonths(1);
        for (Long employeeId : activeEmployees(month.atEndOfMonth())) {
            try {
                monthlyService.generate(employeeId, month.toString());
            } catch (RuntimeException exception) {
                LOG.warn("考勤月报定时生成失败，employeeId={}, month={}, failureType={}",
                        employeeId, month, exception.getClass().getSimpleName());
            }
        }
    }

    private List<Long> activeEmployees(LocalDate date) {
        return memberMapper.selectList(new LambdaQueryWrapper<AttendanceGroupMember>()
                        .le(AttendanceGroupMember::getEffectiveStartDate, date)
                        .and(wrapper -> wrapper.isNull(AttendanceGroupMember::getEffectiveEndDate)
                                .or().ge(AttendanceGroupMember::getEffectiveEndDate, date)))
                .stream().map(AttendanceGroupMember::getEmployeeId).distinct().toList();
    }
}
