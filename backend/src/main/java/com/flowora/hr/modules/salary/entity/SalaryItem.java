package com.flowora.hr.modules.salary.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("sal_salary_item")
public class SalaryItem {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long accountId;
    private String itemCode;
    private String itemName;
    private String itemType;
    private String formulaExpression;
    private BigDecimal defaultAmount;
    private Boolean isEditable;
    private Integer sortOrder;
    private String status;
    @TableLogic private Integer isDeleted;
}
