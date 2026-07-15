package com.flowora.hr.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data @TableName("system_audit_log")
public class SystemAuditLog {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long operatorUserId; private String operatorName; private String module; private String operation; private String businessType; private Long businessId;
    private String requestId; private String requestMethod; private String requestUri; private String clientIp; private String userAgent;
    private String oldValue; private String newValue; private String operationStatus; private String errorMessage; private LocalDateTime createTime;
}
