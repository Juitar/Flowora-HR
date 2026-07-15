package com.flowora.hr.modules.report.integration;

import java.util.List;

public interface ReportCurrentUserGateway {
    Long currentUserId();

    Long currentEmployeeId();

    List<Long> resolveEmployeeScope(String permissionCode, List<Long> requestedEmployeeIds);

    List<Long> resolveDepartmentScope(String permissionCode, List<Long> requestedDepartmentIds);

    List<String> resolveDataQualityDomains(List<String> requestedDomains);

    boolean canAccessExportTask(Long taskId);

    boolean canManageQualityIssue(Long issueId);
}
