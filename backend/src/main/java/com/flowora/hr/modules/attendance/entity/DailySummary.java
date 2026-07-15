package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("att_daily_summary")
public class DailySummary {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long employeeId;
    private LocalDate workDate;
    private LocalDateTime onDutyTime;
    private LocalDateTime offDutyTime;
    private Integer lateMinutes;
    private Integer earlyLeaveMinutes;
    private BigDecimal absenceHours;
    private BigDecimal leaveHours;
    private BigDecimal overtimeHours;
    private String attendanceResult;
    private LocalDateTime calcTime;
}
