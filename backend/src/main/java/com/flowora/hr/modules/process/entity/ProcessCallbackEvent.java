package com.flowora.hr.modules.process.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("process_callback_event")
public class ProcessCallbackEvent {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String eventId;
    private Long instanceId;
    private String businessModule;
    private Long businessId;
    private String result;
    private String callbackKey;
    private String payloadJson;
    private String payloadHash;
    private String deliveryStatus;
    private Integer retryCount;
    private LocalDateTime nextRetryTime;
    private String lastErrorCode;
    private String lastError;
    private String consumerName;
    private String consumerStatus;
    private String ackRequestId;
    private LocalDateTime acknowledgedAt;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
