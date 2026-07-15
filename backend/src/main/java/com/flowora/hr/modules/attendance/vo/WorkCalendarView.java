package com.flowora.hr.modules.attendance.vo;

import java.time.LocalDate;

public record WorkCalendarView(Long id, LocalDate calendarDate, String dayType,
                               String holidayName, String remark) {
}
