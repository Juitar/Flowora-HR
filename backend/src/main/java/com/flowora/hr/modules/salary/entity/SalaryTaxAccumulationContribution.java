package com.flowora.hr.modules.salary.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sal_tax_accumulation_contribution")
public class SalaryTaxAccumulationContribution {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long batchId;
    private Long employeeId;
    private Integer taxYear;
    private BigDecimal beforeAccumulatedIncome;
    private BigDecimal beforeAccumulatedDeduction;
    private BigDecimal beforeAccumulatedSpecialDeduction;
    private BigDecimal beforeAccumulatedTaxableIncome;
    private BigDecimal beforeAccumulatedTax;
    private BigDecimal beforeAccumulatedPaidTax;
    private BigDecimal afterAccumulatedIncome;
    private BigDecimal afterAccumulatedDeduction;
    private BigDecimal afterAccumulatedSpecialDeduction;
    private BigDecimal afterAccumulatedTaxableIncome;
    private BigDecimal afterAccumulatedTax;
    private BigDecimal afterAccumulatedPaidTax;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
