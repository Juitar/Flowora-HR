package com.flowora.hr.modules.process.integration;

import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.process.mapper.ProcessTaskMapper;
import com.flowora.hr.modules.process.service.PendingApprovalQueryService;
import com.flowora.hr.modules.process.service.impl.PendingApprovalQueryServiceImpl;
import com.flowora.hr.modules.report.integration.ReportPendingApprovalGateway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportPendingApprovalGatewayAdapterTests {
    private final ProcessTaskMapper taskMapper = mock(ProcessTaskMapper.class);
    private final UserIdentityQueryService identities = mock(UserIdentityQueryService.class);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void assemblesAndReturnsTheSpecifiedUsersCountWithoutAnHttpLoginContext() {
        SecurityContextHolder.clearContext();
        when(identities.findActiveByUserId(77L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(77L, 177L, "报表查询人")));
        when(taskMapper.countPending(77L, null, null, null, null)).thenReturn(6L);

        contextRunner().run(context -> {
            assertThat(context).hasSingleBean(PendingApprovalQueryService.class);
            assertThat(context).hasSingleBean(ReportPendingApprovalGateway.class);
            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();

            int result = context.getBean(ReportPendingApprovalGateway.class)
                    .countPending(77L, "hr-overview-request-1");

            assertThat(result).isEqualTo(6);
            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        });
    }

    private ApplicationContextRunner contextRunner() {
        return new ApplicationContextRunner()
                .withBean(ProcessTaskMapper.class, () -> taskMapper)
                .withBean(UserIdentityQueryService.class, () -> identities)
                .withUserConfiguration(PendingApprovalQueryServiceImpl.class,
                        ReportPendingApprovalGatewayAdapter.class);
    }
}
