package com.flowora.hr.modules.attendance.dto;

import jakarta.validation.Valid;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
public class AttendanceGroupCommand {
    @NotBlank private String groupName;
    @NotBlank private String workType;
    private LocalTime workStartTime;
    private LocalTime workEndTime;
    private LocalTime checkinStartTime;
    private LocalTime checkoutEndTime;
    @Min(0) private Integer flexibleMinutes;
    @Min(0) @Max(1440) private Integer lateThresholdMinutes;
    @Min(0) @Max(1440) private Integer earlyLeaveThresholdMinutes;
    @NotNull private Boolean needGps;
    @NotBlank private String status;
    @Valid @NotEmpty private List<Scope> scopes;
    @Valid private List<Point> points;

    @Data
    public static class Scope {
        @NotBlank private String scopeType;
        @NotNull @JsonSerialize(using = ToStringSerializer.class) private Long scopeId;
        @NotNull private LocalDate effectiveStartDate;
        private LocalDate effectiveEndDate;
    }

    @Data
    public static class Point {
        @NotBlank private String pointName;
        @NotNull private java.math.BigDecimal longitude;
        @NotNull private java.math.BigDecimal latitude;
        @NotNull @Min(1) private Integer radiusMeters;
        @NotBlank private String status;
    }
}
