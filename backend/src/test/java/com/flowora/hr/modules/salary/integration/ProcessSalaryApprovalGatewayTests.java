package com.flowora.hr.modules.salary.integration;

import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.process.dto.StartProcessCommand;
import com.flowora.hr.modules.process.service.ProcessApplicationService;
import com.flowora.hr.modules.process.vo.ProcessDetailVO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProcessSalaryApprovalGatewayTests {
    @Test
    void startsSalaryBatchThroughPublicProcessService() {
        ProcessApplicationService processes = mock(ProcessApplicationService.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        when(identities.findByUserId(9L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(9L, 100L, "申请人")));
        when(processes.start(any(StartProcessCommand.class), any())).thenReturn(new ProcessDetailVO(
                "1000", "SALARY_BATCH_APPROVAL", "SAL-1", "薪资审批", null, "申请人", "RUNNING", 2,
                null, null, null, null, List.of(), List.of()));
        ProcessSalaryApprovalGateway gateway = new ProcessSalaryApprovalGateway(processes, identities);

        SalaryApprovalStartResult result = gateway.start(new SalaryApprovalStartRequest(
                "SALARY_BATCH_APPROVAL", "SALARY", 1L, "SAL-1", "薪资审批", 9L,
                "salaryBatchCallback", Map.of(), "request-1", 1));

        ArgumentCaptor<StartProcessCommand> request = ArgumentCaptor.forClass(StartProcessCommand.class);
        verify(processes).start(request.capture(), any());
        assertThat(result).isEqualTo(new SalaryApprovalStartResult(1000L, "RUNNING", 2));
        assertThat(request.getValue().variables()).isEmpty();
        assertThat(request.getValue().callbackKey()).isEqualTo("salaryBatchCallback");
    }
}
