package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.process.entity.ProcessOutboxEvent;
import com.flowora.hr.modules.process.mapper.ProcessOutboxEventMapper;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import com.flowora.hr.modules.process.model.ProcessOutboxStatus;
import com.flowora.hr.modules.process.service.ProcessOutboxManagementService;
import com.flowora.hr.modules.process.vo.PageVO;
import com.flowora.hr.modules.process.vo.ProcessOutboxEventVO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ProcessOutboxManagementServiceImpl implements ProcessOutboxManagementService {
    private final ProcessOutboxEventMapper outboxMapper;

    public ProcessOutboxManagementServiceImpl(ProcessOutboxEventMapper outboxMapper) {
        this.outboxMapper = outboxMapper;
    }

    @Override
    public PageVO<ProcessOutboxEventVO> list(long page, long pageSize,
                                             ProcessOutboxStatus status, String eventType) {
        long safePage = Math.max(1, page);
        long safePageSize = Math.min(100, Math.max(1, pageSize));
        String safeEventType = eventType(eventType);
        long offset = (safePage - 1) * safePageSize;
        var records = outboxMapper.selectPage(status == null ? null : status.name(), safeEventType,
                        offset, safePageSize)
                .stream().map(this::view).toList();
        return new PageVO<>(outboxMapper.countPage(status == null ? null : status.name(), safeEventType),
                safePage, safePageSize, records);
    }

    @Override
    @Transactional
    public ProcessOutboxEventVO retry(Long id, AuthPrincipal principal) {
        LocalDateTime retriedAt = LocalDateTime.now();
        if (outboxMapper.manualRetry(id, principal.userId(), retriedAt) != 1) {
            ProcessOutboxEvent current = outboxMapper.selectById(id);
            if (current == null) {
                throw new BusinessException(ProcessErrorCode.OUTBOX_EVENT_NOT_FOUND,
                        "审批投递事件不存在", HttpStatus.NOT_FOUND);
            }
            throw new BusinessException(ProcessErrorCode.OUTBOX_RETRY_CONFLICT,
                    "仅失败或已终止的投递事件可以人工重投", HttpStatus.CONFLICT, view(current));
        }
        return view(outboxMapper.selectById(id));
    }

    private String eventType(String value) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.trim();
        if (normalized.length() > 64) {
            throw new BusinessException(ProcessErrorCode.OUTBOX_FILTER_INVALID,
                    "事件类型筛选长度不能超过 64 个字符", HttpStatus.BAD_REQUEST);
        }
        return normalized;
    }

    private ProcessOutboxEventVO view(ProcessOutboxEvent event) {
        return new ProcessOutboxEventVO(event.getId().toString(), event.getEventId(),
                event.getAggregateType(), event.getAggregateId().toString(), event.getEventType(),
                event.getStatus(), value(event.getRetryCount()), event.getNextRetryTime(),
                event.getPublishedAt(), event.getErrorMessage(), value(event.getManualRetryCount()),
                id(event.getLastManualRetryBy()), event.getLastManualRetryAt(),
                event.getCreateTime(), event.getUpdateTime());
    }

    private int value(Integer value) {
        return value == null ? 0 : value;
    }

    private String id(Long value) {
        return value == null ? null : value.toString();
    }
}
