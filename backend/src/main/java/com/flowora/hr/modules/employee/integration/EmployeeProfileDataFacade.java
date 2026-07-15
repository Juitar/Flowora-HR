package com.flowora.hr.modules.employee.integration;

import com.flowora.hr.modules.employee.dto.UpdateEmployeeRequest;
import com.flowora.hr.modules.employee.service.EmployeeApplicationService;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.profile.service.ProfileDataFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Employee-profile portion of personal center, backed by the exported employee services. */
@Component @RequiredArgsConstructor
public class EmployeeProfileDataFacade implements ProfileDataFacade {
    private final EmployeeQueryService employees; private final EmployeeApplicationService applications;
    @Override public Map<String,Object> profile(Long employeeId) { var e=employees.detail(employeeId); Map<String,Object> result=new LinkedHashMap<>(); result.put("employeeId",e.id()); result.put("employeeNo",e.employeeNo()); result.put("accountStatus",e.accountStatus()); result.put("status",e.status()); result.put("hireDate",e.hireDate()); result.put("personalInfo",e.personalInfo()); result.put("workInfo",e.workInfo()); return result; }
    @Override public Map<String,Object> attendance(Long employeeId,String month) { return Map.of("month",month,"records",List.of()); }
    @Override public List<Map<String,Object>> payslips(Long employeeId,Integer year) { return List.of(); }
    @Override public Optional<Map<String,Object>> payslip(Long employeeId,Long payslipId) { return Optional.empty(); }
    @Override public Map<String,Object> dashboard(Long employeeId) { return Map.of("profile",profile(employeeId)); }
    @Override public void updateEditableInfo(Long employeeId,Map<String,Object> changes,Integer version) { applications.update(employeeId,new UpdateEmployeeRequest(version,changes)); }
}
