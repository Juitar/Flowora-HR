package com.flowora.hr.modules.attendance.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDate;

public record WorkCalendarView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                               LocalDate calendarDate, String dayType,
                               String holidayName, String remark) {
}
