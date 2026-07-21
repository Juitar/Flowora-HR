package com.flowora.hr.modules.salary.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("sal_salary_profile_snapshot")
public class SalaryProfileSnapshot {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long batchId;
    private Long employeeId;
    private Long accountId;
    private BigDecimal baseSalary;
    private BigDecimal positionAllowance;
    private BigDecimal performanceBase;
    private BigDecimal probationRatio;
    private BigDecimal socialSecurityBase;
    private BigDecimal socialSecurityRate;
    private BigDecimal housingFundBase;
    private BigDecimal housingFundRate;
    private LocalDate effectiveStartDate;
    private LocalDate effectiveEndDate;
    private LocalDateTime createTime;
}
