package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.process.mapper.ProcessTaskMapper;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PendingApprovalQueryServiceImplTests {
    private final ProcessTaskMapper taskMapper = mock(ProcessTaskMapper.class);
    private final UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
    private final PendingApprovalQueryServiceImpl service =
            new PendingApprovalQueryServiceImpl(taskMapper, identities);

    @Test
    void countsTheSpecifiedActiveUsersPendingApprovals() {
        when(identities.findActiveByUserId(77L)).thenReturn(Optional.of(identity(77L)));
        when(taskMapper.countPending(77L, null, null, null, null)).thenReturn(4L);

        assertThat(service.countPending(77L, "report-request-1")).isEqualTo(4);

        verify(taskMapper).countPending(77L, null, null, null, null);
    }

    @Test
    void neverReturnsANegativeCount() {
        when(identities.findActiveByUserId(77L)).thenReturn(Optional.of(identity(77L)));
        when(taskMapper.countPending(77L, null, null, null, null)).thenReturn(-1L);

        assertThat(service.countPending(77L, "report-request-2")).isZero();
    }

    @Test
    void rejectsInvalidRequestIdsBeforeAccessingData() {
        assertThatThrownBy(() -> service.countPending(77L, " "))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo(ProcessErrorCode.PENDING_STATISTICS_QUERY_INVALID));

        verify(identities, never()).findActiveByUserId(77L);
        verify(taskMapper, never()).countPending(77L, null, null, null, null);
    }

    @Test
    void rejectsInactiveOrMissingRequesters() {
        when(identities.findActiveByUserId(77L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.countPending(77L, "report-request-3"))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo(ProcessErrorCode.PENDING_STATISTICS_QUERY_INVALID));

        verify(taskMapper, never()).countPending(77L, null, null, null, null);
    }

    private UserIdentityQueryService.UserIdentity identity(Long userId) {
        return new UserIdentityQueryService.UserIdentity(userId, 177L, "报表查询人");
    }
}
