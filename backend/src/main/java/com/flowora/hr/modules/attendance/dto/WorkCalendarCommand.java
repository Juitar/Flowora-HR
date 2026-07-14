package com.flowora.hr.modules.attendance.dto;

import java.time.LocalDate;

public record WorkCalendarCommand(LocalDate calendarDate, String dayType, String holidayName, String remark) {
}
