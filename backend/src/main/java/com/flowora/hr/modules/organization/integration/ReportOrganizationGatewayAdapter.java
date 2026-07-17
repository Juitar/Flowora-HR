package com.flowora.hr.modules.organization.integration;

import com.flowora.hr.modules.organization.enums.OrganizationLoadMode;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import com.flowora.hr.modules.organization.vo.DepartmentVO;
import com.flowora.hr.modules.report.integration.ReportOrganizationGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Component @RequiredArgsConstructor
public class ReportOrganizationGatewayAdapter implements ReportOrganizationGateway {
    private final OrganizationQueryService organizations;
    @Override public Map<Long,String> departmentNames(Set<Long> ids, LocalDateTime time, Long requesterId) {
        if (requesterId == null) throw new IllegalStateException("Report caller is required");
        Map<Long,String> result = new LinkedHashMap<>(); for (DepartmentVO root : organizations.departmentTree(time)) collect(root, ids, result); return result;
    }

    private void collect(DepartmentVO department, Set<Long> ids, Map<Long,String> result) { if (ids.contains(department.id())) result.put(department.id(), department.name()); if (department.children()!=null) for (DepartmentVO child:department.children()) collect(child,ids,result); }
}
