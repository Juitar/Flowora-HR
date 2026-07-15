package com.flowora.hr.modules.process.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("process_callback_retry_audit")
public class ProcessCallbackRetryAudit {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String eventId;
    private String requestId;
    private String retryFromStatus;
    private String reason;
    private LocalDateTime createTime;
}
