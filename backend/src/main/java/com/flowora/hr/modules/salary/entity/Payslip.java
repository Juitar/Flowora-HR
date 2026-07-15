package com.flowora.hr.modules.salary.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sal_payslip")
public class Payslip {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long batchId;
    private Long employeeId;
    private String salaryMonth;
    private BigDecimal grossSalary;
    private BigDecimal deductionAmount;
    private BigDecimal taxAmount;
    private BigDecimal netSalary;
    private String calculationStatus;
    private String anomalyMessage;
    private String publishStatus;
    private LocalDateTime firstReadTime;
    @TableLogic private Integer isDeleted;
}
