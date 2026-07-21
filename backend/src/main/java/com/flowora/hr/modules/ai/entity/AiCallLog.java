package com.flowora.hr.modules.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_call_log")
public class AiCallLog {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String requestId;
    private Long userId;
    private Long sessionId;
    private Long messageId;
    private String pageRoute;
    private String intentType;
    private String toolCode;
    private String permissionResult;
    private String modelName;
    private Integer tokens;
    private Integer latencyMs;
    private String status;
    private String resultSummary;
    private LocalDateTime createTime;
}
