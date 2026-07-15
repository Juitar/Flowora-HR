package com.flowora.hr.modules.salary.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sal_batch_cancel_operation")
public class SalaryBatchCancelOperation {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private String requestId;
    private Long batchId;
    private Integer expectedVersion;
    private Long operatorId;
    private String reason;
    private LocalDateTime processedTime;
}
