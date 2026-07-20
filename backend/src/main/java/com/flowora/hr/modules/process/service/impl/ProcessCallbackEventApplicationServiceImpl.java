package com.flowora.hr.modules.process.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.entity.ProcessCallbackEvent;
import com.flowora.hr.modules.process.entity.ProcessCallbackRetryAudit;
import com.flowora.hr.modules.process.mapper.ProcessCallbackEventMapper;
import com.flowora.hr.modules.process.mapper.ProcessCallbackRetryAuditMapper;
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
    private final ProcessCallbackRetryAuditMapper retryAuditMapper;
    private final ProcessCallbackPayloadIntegrity payloadIntegrity;

    public ProcessCallbackEventApplicationServiceImpl(ProcessCallbackEventMapper mapper,
                                                      ProcessCallbackRetryAuditMapper retryAuditMapper,
                                                      ProcessCallbackPayloadIntegrity payloadIntegrity) {
        this.mapper = mapper;
        this.retryAuditMapper = retryAuditMapper;
        this.payloadIntegrity = payloadIntegrity;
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

    @Override
    @Transactional
    public void retry(String eventId, String requestId, String reason) {
        if (blank(eventId) || eventId.length() > 64 || blank(requestId) || requestId.length() > 64
                || blank(reason)) {
            throw invalid("审批完成事件人工重投参数不合法");
        }
        String safeReason = limit(reason.strip(), 500);
        ProcessCallbackRetryAudit replay = retryAuditMapper.selectOne(
                new LambdaQueryWrapper<ProcessCallbackRetryAudit>()
                        .eq(ProcessCallbackRetryAudit::getRequestId, requestId));
        if (replay != null) {
            if (Objects.equals(replay.getEventId(), eventId)
                    && Objects.equals(replay.getReason(), safeReason)) return;
            throw invalid("审批完成事件人工重投幂等键已用于其他请求");
        }

        ProcessCallbackEvent event = mapper.selectOne(new LambdaQueryWrapper<ProcessCallbackEvent>()
                .eq(ProcessCallbackEvent::getEventId, eventId));
        if (event == null) throw invalid("审批完成事件不存在");
        if (!("DEAD".equals(event.getDeliveryStatus()) || "FAILED".equals(event.getConsumerStatus()))) {
            throw invalid("仅允许重投 DEAD 或 FAILED 的审批完成事件");
        }
        repairLegacyHashIfNecessary(event);
        payloadIntegrity.verify(event);

        ProcessCallbackRetryAudit audit = new ProcessCallbackRetryAudit();
        audit.setEventId(eventId);
        audit.setRequestId(requestId);
        audit.setRetryFromStatus("DEAD".equals(event.getDeliveryStatus())
                ? "DEAD" : event.getConsumerStatus());
        audit.setReason(safeReason);
        audit.setCreateTime(LocalDateTime.now());
        if (retryAuditMapper.insert(audit) != 1) throw invalid("审批完成事件人工重投审计写入失败");
        if (mapper.resetForManualRetry(event.getId(), LocalDateTime.now()) != 1) {
            throw invalid("审批完成事件状态已变化，人工重投失败");
        }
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

    private void repairLegacyHashIfNecessary(ProcessCallbackEvent event) {
        try {
            if (payloadIntegrity.matches(event)) return;
            String repairedHash = payloadIntegrity.trustedLegacyHash(event);
            if (mapper.repairPayloadHashForManualRetry(event.getId(), event.getPayloadHash(),
                    repairedHash, LocalDateTime.now()) != 1) {
                throw invalid("审批完成事件载荷哈希在人工修复时已变化");
            }
            event.setPayloadHash(repairedHash);
        } catch (IllegalStateException exception) {
            throw invalid(exception.getMessage());
        }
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
