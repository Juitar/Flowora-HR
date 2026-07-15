package com.flowora.hr.modules.report.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("rpt_dept_monthly_summary")
public class ReportDeptMonthlySummary {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long departmentId;
    private String summaryMonth;
    private Integer employeeCount;
    private Integer newEmployeeCount;
    private Integer leaveEmployeeCount;
    private BigDecimal attendanceRate;
    private Integer lateCount;
    private Integer leaveRequestEmployeeCount;
    private Integer earlyLeaveCount;
    private BigDecimal absenceDays;
    private BigDecimal overtimeHours;
    private BigDecimal salaryCost;
    private BigDecimal avgSalary;
    private String qualityStatus;
    private LocalDateTime qualityCheckedTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
