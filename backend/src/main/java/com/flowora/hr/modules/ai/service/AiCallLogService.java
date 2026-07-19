package com.flowora.hr.modules.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.ai.entity.AiCallLog;
import com.flowora.hr.modules.ai.entity.AiMessage;
import com.flowora.hr.modules.ai.mapper.AiCallLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AiCallLogService {
    private static final int SUMMARY_LIMIT = 1_000;
    private final AiCallLogMapper mapper;
    private final ObjectMapper json;

    public void record(AiMessage message, String pageRoute, String toolCode, String status,
                       String errorCode, String permissionScope, long latencyMs) {
        AiCallLog value = new AiCallLog();
        value.setRequestId(message.getRequestId());
        value.setUserId(message.getUserId());
        value.setSessionId(message.getSessionId());
        value.setMessageId(message.getId());
        value.setPageRoute(pageRoute);
        value.setIntentType(message.getIntentType());
        value.setToolCode(toolCode);
        value.setPermissionResult(permissionScope == null ? "ALLOWED" : permissionScope);
        value.setModelName(message.getModelName());
        value.setTokens(sum(message.getPromptTokens(), message.getCompletionTokens()));
        value.setLatencyMs(Math.toIntExact(Math.min(Integer.MAX_VALUE, Math.max(0, latencyMs))));
        value.setStatus(status);
        value.setResultSummary(summary(message, errorCode));
        mapper.insert(value);
    }

    public PageResult<AiCallLog> page(long page, long size, LocalDateTime startTime, LocalDateTime endTime,
                                      Long userId, String module, String status) {
        LambdaQueryWrapper<AiCallLog> query = new LambdaQueryWrapper<AiCallLog>()
                .ge(startTime != null, AiCallLog::getCreateTime, startTime)
                .le(endTime != null, AiCallLog::getCreateTime, endTime)
                .eq(userId != null, AiCallLog::getUserId, userId)
                .eq(status != null && !status.isBlank(), AiCallLog::getStatus, status)
                .likeRight(module != null && !module.isBlank(), AiCallLog::getPageRoute, "/" + module)
                .orderByDesc(AiCallLog::getCreateTime)
                .orderByDesc(AiCallLog::getId);
        Page<AiCallLog> result = mapper.selectPage(new Page<>(page, size), query);
        return new PageResult<>(result.getTotal(), page, size, result.getRecords());
    }

    private String summary(AiMessage message, String errorCode) {
        try {
            Map<String, Object> value = new LinkedHashMap<>();
            value.put("summary", "Assistant message finalized");
            value.put("errorCode", errorCode);
            value.put("warnings", truncate(message.getWarnings()));
            return json.writeValueAsString(value);
        } catch (Exception ignored) {
            return "{\"summary\":\"AI call completed\"}";
        }
    }

    private String truncate(String value) {
        if (value == null) return null;
        String sanitized = value.replaceAll("(?i)(password|token|authorization|idcard|bankcard|salary)[^,;}]*", "[REDACTED]");
        return sanitized.length() <= SUMMARY_LIMIT ? sanitized : sanitized.substring(0, SUMMARY_LIMIT);
    }

    private Integer sum(Integer first, Integer second) {
        if (first == null && second == null) return null;
        return Math.max(0, first == null ? 0 : first) + Math.max(0, second == null ? 0 : second);
    }
}
