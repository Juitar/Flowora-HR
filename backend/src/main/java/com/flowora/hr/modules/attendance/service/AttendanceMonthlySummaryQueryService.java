package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummary;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummaryQuery;

import java.util.List;

/**
 * 考勤模块向薪资、报表导出的受控月报读取能力。
 * 不提供原始打卡、请假、加班或未确认月报。
 */
public interface AttendanceMonthlySummaryQueryService {
    List<ConfirmedMonthlySummary> queryConfirmed(ConfirmedMonthlySummaryQuery query);
}
