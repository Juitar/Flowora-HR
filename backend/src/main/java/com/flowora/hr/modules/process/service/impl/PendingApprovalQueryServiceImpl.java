package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.process.mapper.ProcessTaskMapper;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import com.flowora.hr.modules.process.service.PendingApprovalQueryService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PendingApprovalQueryServiceImpl implements PendingApprovalQueryService {
    private static final int MAX_REQUEST_ID_LENGTH = 64;

    private final ProcessTaskMapper taskMapper;
    private final UserIdentityQueryService identities;

    public PendingApprovalQueryServiceImpl(ProcessTaskMapper taskMapper,
                                           UserIdentityQueryService identities) {
        this.taskMapper = taskMapper;
        this.identities = identities;
    }

    @Override
    public int countPending(Long requesterId, String requestId) {
        validate(requesterId, requestId);
        if (identities.findActiveByUserId(requesterId).isEmpty()) {
            throw new BusinessException(ProcessErrorCode.PENDING_STATISTICS_QUERY_INVALID,
                    "待办统计查询人无效", HttpStatus.FORBIDDEN);
        }
        long count = taskMapper.countPending(requesterId, null, null, null, null);
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, count));
    }

    private void validate(Long requesterId, String requestId) {
        if (requesterId == null || requesterId <= 0 || requestId == null
                || requestId.isBlank() || requestId.length() > MAX_REQUEST_ID_LENGTH) {
            throw new BusinessException(ProcessErrorCode.PENDING_STATISTICS_QUERY_INVALID,
                    "待办统计查询参数无效", HttpStatus.BAD_REQUEST);
        }
    }
}
