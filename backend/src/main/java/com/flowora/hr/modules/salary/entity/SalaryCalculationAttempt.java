package com.flowora.hr.modules.salary.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sal_salary_calculation_attempt")
public class SalaryCalculationAttempt {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long batchId;
    private Integer attemptNo;
    private String triggerType;
    private String status;
    private String failureType;
    private String errorCode;
    private String errorMessage;
    private String handlingRemark;
    private LocalDateTime startedTime;
    private LocalDateTime finishedTime;
    private Long operatorId;
    private LocalDateTime createTime;
}
