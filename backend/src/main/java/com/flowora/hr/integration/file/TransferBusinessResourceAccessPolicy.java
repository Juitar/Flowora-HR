package com.flowora.hr.integration.file;

import com.flowora.hr.common.security.BusinessResourceAccessPolicy;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.transfer.service.TransferApplicationService;
import com.flowora.hr.modules.transfer.service.TransferExportAccessQueryService;
import com.flowora.hr.modules.employee.service.EmployeeOnboardingImportTaskService;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class TransferBusinessResourceAccessPolicy implements BusinessResourceAccessPolicy {
    private static final Set<String> BUSINESS_TYPES = Set.of(
            "ONBOARDING_MATERIAL", "RESIGNATION_HANDOVER", "EMPLOYEE_FLOW_EXPORT",
            "ONBOARD_IMPORT_SOURCE", "ONBOARD_IMPORT_RESULT");
    private final TransferApplicationService transfers;
    private final TransferExportAccessQueryService exports;
    private final EmployeeOnboardingImportTaskService onboardingImports;

    public TransferBusinessResourceAccessPolicy(TransferApplicationService transfers,
                                                TransferExportAccessQueryService exports,
                                                EmployeeOnboardingImportTaskService onboardingImports) {
        this.transfers = transfers;
        this.exports = exports;
        this.onboardingImports = onboardingImports;
    }

    @Override
    public Set<String> businessTypes() {
        return BUSINESS_TYPES;
    }

    @Override
    public boolean canAccess(CurrentUser user, String businessType, Long businessId, String action) {
        if ("EMPLOYEE_FLOW_EXPORT".equals(businessType)) {
            return user.hasAuthority("emp-flow:transfer:admin")
                    || exports.isOwnedBy(businessId, user.userId());
        }
        if ("ONBOARD_IMPORT_SOURCE".equals(businessType) || "ONBOARD_IMPORT_RESULT".equals(businessType)) {
            return user.hasAuthority("emp-flow:transfer:admin")
                    || onboardingImports.isOwnedBy(businessId, user.userId());
        }
        transfers.detail(businessId);
        return true;
    }
}
