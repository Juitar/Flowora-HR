package com.flowora.hr.modules.process.routing;

import com.flowora.hr.modules.employee.service.EmployeeDirectoryService;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.transfer.service.TransferApprovalApplicationService;
import com.flowora.hr.modules.transfer.vo.ApprovalContextVO;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DirectManagerApprovalActorResolverTests {
    @Test
    void resolvesManagerOfTransferSubjectInsteadOfApplicant() {
        EmployeeDirectoryService employees = mock(EmployeeDirectoryService.class);
        TransferApprovalApplicationService transfers = mock(TransferApprovalApplicationService.class);
        when(transfers.getApprovalContext(20L)).thenReturn(new ApprovalContextVO(
                20L, "TFR-20", "RESIGNATION", 3001L, null, null, 1L, null, 9001L, 2));
        when(employees.resolveDirectManager(3001L)).thenReturn(
                new EmployeeDirectoryService.ApprovalCandidate(1002L, 3002L, "直属上级"));
        ProcessInstance instance = new ProcessInstance();
        instance.setBusinessModule("EMP_FLOW");
        instance.setBusinessId(20L);
        instance.setApplicantEmployeeId(9001L);

        var result = new DirectManagerApprovalActorResolver(employees, transfers).resolve(instance,
                new ApprovalNodeDefinition("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER));

        assertThat(result.userId()).isEqualTo(1002L);
        assertThat(result.employeeId()).isEqualTo(3002L);
        verify(employees).resolveDirectManager(3001L);
    }

    @Test
    void keepsApplicantManagerRoutingForOtherBusinessModules() {
        EmployeeDirectoryService employees = mock(EmployeeDirectoryService.class);
        TransferApprovalApplicationService transfers = mock(TransferApprovalApplicationService.class);
        ProcessInstance instance = new ProcessInstance();
        instance.setBusinessModule("ATTENDANCE");
        instance.setApplicantEmployeeId(3001L);

        new DirectManagerApprovalActorResolver(employees, transfers).resolve(instance,
                new ApprovalNodeDefinition("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER));

        verify(employees).resolveDirectManager(3001L);
    }
}
