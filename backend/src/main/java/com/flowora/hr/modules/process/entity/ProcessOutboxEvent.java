package com.flowora.hr.modules.process.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("process_outbox_event")
public class ProcessOutboxEvent {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String eventId;
    private String aggregateType;
    private Long aggregateId;
    private String eventType;
    private String payloadJson;
    private String status;
    private Integer retryCount;
    private LocalDateTime nextRetryTime;
    private LocalDateTime publishedAt;
    private String errorMessage;
    private String lockToken;
    private LocalDateTime lockedUntil;
    private Integer manualRetryCount;
    private Long lastManualRetryBy;
    private LocalDateTime lastManualRetryAt;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
