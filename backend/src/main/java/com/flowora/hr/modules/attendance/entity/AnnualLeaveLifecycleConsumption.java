package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("att_annual_leave_lifecycle_consumption")
public class AnnualLeaveLifecycleConsumption {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private String eventId;
    private String eventType;
    private Long employeeId;
    private LocalDate hireDate;
    private LocalDate effectiveDate;
    private Integer balanceYear;
    private BigDecimal entitlementHours;
    private BigDecimal remainingHours;
    private BigDecimal overdrawHours;
    private Boolean manualSalaryAdjustmentRequired;
    private LocalDateTime processedTime;
}
