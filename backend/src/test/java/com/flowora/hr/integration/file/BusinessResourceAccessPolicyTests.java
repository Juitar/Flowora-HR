package com.flowora.hr.integration.file;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.report.service.ReportExportQueryService;
import com.flowora.hr.modules.process.service.ProcessAttachmentAccessService;
import com.flowora.hr.modules.transfer.service.TransferApplicationService;
import com.flowora.hr.modules.transfer.service.TransferExportAccessQueryService;
import com.flowora.hr.modules.employee.service.EmployeeOnboardingImportTaskService;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class BusinessResourceAccessPolicyTests {
    @Test
    void processAttachmentsDelegateToThePublicProcessAccessContract() {
        ProcessAttachmentAccessService processes = mock(ProcessAttachmentAccessService.class);
        when(processes.canAccess(any(CurrentUser.class), eq(15L), eq("view"))).thenReturn(true);
        ProcessBusinessResourceAccessPolicy policy = new ProcessBusinessResourceAccessPolicy(processes);

        assertThat(policy.businessTypes()).containsExactly("PROCESS_INSTANCE");
        assertThat(policy.canAccess(user(Set.of("process:instance:view")),
                "PROCESS_INSTANCE", 15L, "view")).isTrue();
        assertThat(policy.canAccess(user(Set.of()), "REPORT_EXPORT", 15L, "view")).isFalse();
        verify(processes).canAccess(any(CurrentUser.class), eq(15L), eq("view"));
    }

    @Test
    void reportExportAccessIsRestrictedToItsRequester() {
        ReportExportQueryService exports = mock(ReportExportQueryService.class);
        when(exports.isOwnedBy(20L, 10L)).thenReturn(true);
        ReportBusinessResourceAccessPolicy policy = new ReportBusinessResourceAccessPolicy(exports);

        assertThat(policy.canAccess(user(Set.of()), "REPORT_EXPORT", 20L, "download")).isTrue();
        verify(exports).isOwnedBy(20L, 10L);
    }

    @Test
    void transferMaterialsReuseThePublicScopedDetailContract() {
        TransferApplicationService transfers = mock(TransferApplicationService.class);
        TransferExportAccessQueryService exports = mock(TransferExportAccessQueryService.class);
        EmployeeOnboardingImportTaskService imports = mock(EmployeeOnboardingImportTaskService.class);
        TransferBusinessResourceAccessPolicy policy =
                new TransferBusinessResourceAccessPolicy(transfers, exports, imports);

        assertThat(policy.canAccess(user(Set.of()), "ONBOARDING_MATERIAL", 30L, "view")).isTrue();
        verify(transfers).detail(30L);

        doThrow(new BusinessException(403, "forbidden")).when(transfers).detail(31L);
        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> policy.canAccess(user(Set.of()), "RESIGNATION_HANDOVER", 31L, "view"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void transferExportsAllowTheOwnerOrAnAuthorizedAdministrator() {
        TransferApplicationService transfers = mock(TransferApplicationService.class);
        TransferExportAccessQueryService exports = mock(TransferExportAccessQueryService.class);
        EmployeeOnboardingImportTaskService imports = mock(EmployeeOnboardingImportTaskService.class);
        when(exports.isOwnedBy(40L, 10L)).thenReturn(true);
        TransferBusinessResourceAccessPolicy policy =
                new TransferBusinessResourceAccessPolicy(transfers, exports, imports);

        assertThat(policy.canAccess(user(Set.of()), "EMPLOYEE_FLOW_EXPORT", 40L, "download")).isTrue();
        assertThat(policy.canAccess(user(Set.of("emp-flow:transfer:admin")),
                "EMPLOYEE_FLOW_EXPORT", 41L, "download")).isTrue();
        verify(exports, never()).isOwnedBy(41L, 10L);
    }

    @Test
    void onboardingImportAttachmentsAllowOnlyOwnerOrAdministrator() {
        TransferApplicationService transfers = mock(TransferApplicationService.class);
        TransferExportAccessQueryService exports = mock(TransferExportAccessQueryService.class);
        EmployeeOnboardingImportTaskService imports = mock(EmployeeOnboardingImportTaskService.class);
        when(imports.isOwnedBy(50L, 10L)).thenReturn(true);
        TransferBusinessResourceAccessPolicy policy = new TransferBusinessResourceAccessPolicy(transfers, exports, imports);

        assertThat(policy.canAccess(user(Set.of()), "ONBOARD_IMPORT_RESULT", 50L, "download")).isTrue();
        assertThat(policy.canAccess(user(Set.of()), "ONBOARD_IMPORT_SOURCE", 51L, "download")).isFalse();
        assertThat(policy.canAccess(user(Set.of("emp-flow:transfer:admin")), "ONBOARD_IMPORT_RESULT", 51L, "download")).isTrue();
    }

    private CurrentUser user(Set<String> authorities) {
        return new CurrentUser(10L, 100L, "E010", authorities);
    }
}
