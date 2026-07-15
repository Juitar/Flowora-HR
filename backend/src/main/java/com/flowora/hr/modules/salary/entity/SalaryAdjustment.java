package com.flowora.hr.modules.salary.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sal_adjustment")
public class SalaryAdjustment {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long batchId;
    private Long employeeId;
    private String itemCode;
    private BigDecimal beforeAmount;
    private BigDecimal afterAmount;
    private String reason;
    private Long operatorId;
    private LocalDateTime createTime;
}
