package com.flowora.hr.modules.attendance.service;

import java.time.LocalDate;

/** 统一解析公司工作日，避免打卡、请假和汇总各自计算周末与节假日。 */
public interface WorkCalendarQueryService {
    String resolveDayType(LocalDate date);

    default boolean isWorkday(LocalDate date) {
        String dayType = resolveDayType(date);
        return "WORKDAY".equals(dayType) || "ADJUSTED_WORKDAY".equals(dayType);
    }
}
