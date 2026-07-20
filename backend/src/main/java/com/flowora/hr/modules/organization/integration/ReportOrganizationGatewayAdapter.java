package com.flowora.hr.modules.organization.integration;

import com.flowora.hr.modules.organization.enums.OrganizationLoadMode;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import com.flowora.hr.modules.report.integration.ReportOrganizationGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

@Component @RequiredArgsConstructor
public class ReportOrganizationGatewayAdapter implements ReportOrganizationGateway {
    private final OrganizationQueryService organizations;
    @Override public Map<Long,String> departmentNames(Set<Long> ids, LocalDateTime time, Long requesterId) {
        if (requesterId == null) throw new IllegalStateException("Report caller is required");
        return organizations.reportDepartmentNames(ids, time);
    }
}
