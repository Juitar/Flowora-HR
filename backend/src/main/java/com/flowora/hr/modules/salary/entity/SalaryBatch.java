package com.flowora.hr.modules.salary.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sal_salary_batch")
public class SalaryBatch {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private String salaryMonth;
    private String batchName;
    private String businessCode;
    private String requestId;
    private String employeeScope;
    private String status;
    private BigDecimal totalGrossSalary;
    private BigDecimal totalDeduction;
    private BigDecimal totalTax;
    private BigDecimal totalNetSalary;
    private Long processInstanceId;
    private Integer submitRound;
    private String lastApprovalResult;
    private String lastApprovalReason;
    private LocalDateTime lastApprovalTime;
    private Long creatorId;
    private Long submitterId;
    private LocalDateTime calculateTime;
    private Integer retryCount;
    private String lastFailureType;
    private String lastFailureMessage;
    private LocalDateTime nextRetryTime;
    private LocalDateTime blockedTime;
    private LocalDateTime submitTime;
    private LocalDateTime approveTime;
    private LocalDateTime publishTime;
    private LocalDateTime paidTime;
    private Long paidOperatorId;
    private String paymentReference;
    private LocalDateTime canceledTime;
    private Long cancelOperatorId;
    private String cancelReason;
    @Version private Integer version;
    @TableLogic private Integer isDeleted;
}
