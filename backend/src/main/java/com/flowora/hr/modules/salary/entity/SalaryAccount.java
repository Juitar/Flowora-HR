package com.flowora.hr.modules.salary.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("sal_salary_account")
public class SalaryAccount {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private String accountName;
    private String description;
    private String scopeType;
    private String scopeValues;
    private LocalDate effectiveDate;
    private String status;
    @TableLogic private Integer isDeleted;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Long creatorId;
    private Long updaterId;
}
