package com.flowora.hr.modules.process.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.entity.ProcessCallbackEvent;
import com.flowora.hr.modules.process.mapper.ProcessCallbackEventMapper;
import com.flowora.hr.modules.process.service.ProcessCallbackEventApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;

@Service
public class ProcessCallbackEventApplicationServiceImpl implements ProcessCallbackEventApplicationService {
    private static final Set<String> ACK_STATUSES = Set.of("CONSUMED", "RETRYABLE_FAILED", "FAILED");
    private final ProcessCallbackEventMapper mapper;

    public ProcessCallbackEventApplicationServiceImpl(ProcessCallbackEventMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void ack(String eventId, String consumerName, String status, String errorCode,
                    String errorSummary, String requestId) {
        if (blank(eventId) || blank(consumerName) || blank(status) || blank(requestId)
                || !ACK_STATUSES.contains(status)) {
            throw invalid("审批完成事件回执参数不合法");
        }
        ProcessCallbackEvent event = mapper.selectOne(new LambdaQueryWrapper<ProcessCallbackEvent>()
                .eq(ProcessCallbackEvent::getEventId, eventId));
        if (event == null) throw invalid("审批完成事件不存在");
        if (requestId.equals(event.getAckRequestId())) {
            if (sameAck(event, consumerName, status, errorCode, errorSummary)) return;
            throw invalid("审批完成事件回执幂等键已用于其他结果");
        }
        if (event.getAckRequestId() != null && !canRecover(event, consumerName, status)) {
            throw invalid("审批完成事件已由其他请求确认");
        }

        event.setConsumerName(consumerName);
        event.setConsumerStatus(status);
        event.setAckRequestId(requestId);
        event.setLastErrorCode(limit(errorCode, 64));
        event.setLastError(limit(errorSummary, 500));
        event.setAcknowledgedAt(LocalDateTime.now());
        event.setDeliveryStatus(deliveryStatus(status));
        if (mapper.updateById(event) != 1) throw invalid("审批完成事件回执写入失败");
    }

    private boolean canRecover(ProcessCallbackEvent event, String consumerName, String status) {
        return "RETRYABLE_FAILED".equals(event.getConsumerStatus())
                && Objects.equals(event.getConsumerName(), consumerName)
                && "CONSUMED".equals(status);
    }

    private boolean sameAck(ProcessCallbackEvent event, String consumerName, String status,
                            String errorCode, String errorSummary) {
        return Objects.equals(event.getConsumerName(), consumerName)
                && Objects.equals(event.getConsumerStatus(), status)
                && Objects.equals(event.getLastErrorCode(), limit(errorCode, 64))
                && Objects.equals(event.getLastError(), limit(errorSummary, 500));
    }

    private String deliveryStatus(String status) {
        return switch (status) {
            case "CONSUMED" -> "SUCCESS";
            case "RETRYABLE_FAILED" -> "RETRYING";
            case "FAILED" -> "FAILED";
            default -> throw invalid("审批完成事件回执状态不合法");
        };
    }

    private String limit(String value, int maxLength) {
        return value == null ? null : value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private BusinessException invalid(String message) {
        return new BusinessException(2_06_001, message, HttpStatus.BAD_REQUEST);
    }
}
