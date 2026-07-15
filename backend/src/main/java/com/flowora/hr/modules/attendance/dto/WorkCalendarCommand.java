package com.flowora.hr.modules.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record WorkCalendarCommand(@NotNull LocalDate calendarDate,
                                  @NotBlank String dayType,
                                  @Size(max = 100) String holidayName,
                                  @Size(max = 500) String remark) {
}
