package com.flowora.hr.modules.salary.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("sal_salary_detail")
public class SalaryDetail {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long batchId;
    private Long employeeId;
    private String itemCode;
    private String itemName;
    private BigDecimal amount;
    private String sourceType;
    private String formulaSnapshot;
    private String remark;
}
