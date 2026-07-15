package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("att_monthly_summary")
public class MonthlySummary {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long employeeId;
    private String summaryMonth;
    private BigDecimal workDays;
    private BigDecimal actualWorkDays;
    private Integer lateCount;
    private Integer lateMinutes;
    private Integer earlyLeaveCount;
    private Integer earlyLeaveMinutes;
    private BigDecimal absenceDays;
    private BigDecimal leaveDays;
    private BigDecimal paidLeaveDays;
    private BigDecimal unpaidLeaveDays;
    private BigDecimal overtimeHours;
    private BigDecimal compTimeHours;
    private BigDecimal payableOvertimeHours;
    private String status;
    private Long lockedBySalaryBatchId;
    private LocalDateTime lockTime;
    private Long reviewerId;
    private LocalDateTime reviewTime;
}
