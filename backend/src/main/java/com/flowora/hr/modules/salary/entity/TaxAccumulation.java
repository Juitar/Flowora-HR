package com.flowora.hr.modules.salary.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sal_tax_accumulation")
public class TaxAccumulation {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long employeeId;
    private Integer taxYear;
    private BigDecimal accumulatedIncome;
    private BigDecimal accumulatedDeduction;
    private BigDecimal accumulatedSpecialDeduction;
    private BigDecimal accumulatedTaxableIncome;
    private BigDecimal accumulatedTax;
    private BigDecimal accumulatedPaidTax;
    @Version private Integer version;
    private LocalDateTime updateTime;
}
