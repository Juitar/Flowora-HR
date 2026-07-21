package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("att_monthly_lock_operation")
public class MonthlyLockOperation {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String requestId;
    private Long employeeId;
    private String summaryMonth;
    private Long salaryBatchId;
    private String operationType;
    private LocalDateTime processedTime;
}
