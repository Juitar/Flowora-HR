package com.flowora.hr.modules.report.integration;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

/** 组织架构 OrganizationQueryService 的部门名称只读适配端口。 */
public interface ReportOrganizationGateway {
    Map<Long, String> departmentNames(Set<Long> departmentIds, LocalDateTime effectiveTime, Long requesterId);
}
