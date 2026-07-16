package com.flowora.hr.integration.file;

import com.flowora.hr.common.security.BusinessResourceAccessPolicy;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.report.service.ReportExportQueryService;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ReportBusinessResourceAccessPolicy implements BusinessResourceAccessPolicy {
    private static final Set<String> BUSINESS_TYPES = Set.of("REPORT_EXPORT");
    private final ReportExportQueryService exports;

    public ReportBusinessResourceAccessPolicy(ReportExportQueryService exports) {
        this.exports = exports;
    }

    @Override
    public Set<String> businessTypes() {
        return BUSINESS_TYPES;
    }

    @Override
    public boolean canAccess(CurrentUser user, String businessType, Long businessId, String action) {
        return exports.isOwnedBy(businessId, user.userId());
    }
}
