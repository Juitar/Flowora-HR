package com.flowora.hr.modules.employee.service;
import com.flowora.hr.common.result.PageResult; import com.flowora.hr.modules.employee.dto.*; import com.flowora.hr.modules.employee.vo.*;
import com.flowora.hr.modules.organization.integration.EmployeeSummary; import java.time.LocalDateTime; import java.util.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize; import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
public interface EmployeeQueryService {
 EmployeePageVO page(EmployeeListQuery query); EmployeeDetailVO detail(Long id); EmployeeDetailVO detailSelf(Long id); FieldPermissionsVO editableFields(Long id);
 PageResult<EmployeeChangeLogView> changeLogs(Long id,long page,long pageSize);
 Map<Long,EmployeeSummary> batchSummaries(Collection<Long> ids,LocalDateTime effectiveTime);
 default EmployeeSummaryBatchResult batchSummary(EmployeeSummaryBatchQuery query) {
  if (query.employeeIds() == null || query.employeeIds().isEmpty() || query.employeeIds().size() > 500)
   throw new IllegalArgumentException("employeeIds must contain 1 to 500 items");
  Set<String> allowed = Set.of("employeeNo","name","departmentId","positionId","positionName","jobLevel","employmentStatus","entryDate","version");
  if (query.fields() != null && !allowed.containsAll(query.fields()))
   throw new IllegalArgumentException("unsupported employee summary field");
  var ids = new LinkedHashSet<>(query.employeeIds());
  var records = batchSummaries(ids, query.effectiveTime());
  var missing = ids.stream().filter(id -> !records.containsKey(id)).toList();
  var values = records.values().stream().toList();
  String version = "employee-" + (query.effectiveTime() == null ? "current" : query.effectiveTime().toString());
  return new EmployeeSummaryBatchResult(values, missing, version);
 }
 EmployeeLifecycleSnapshot lifecycleSnapshot(Long employeeId); List<ProbationEmployeeCandidateVO> probationCandidates();
 List<AttendanceEmployeeCandidateVO> activeEmployeeCandidates(String keyword, long limit);
 boolean hasActiveEmployeeInDepartment(Long departmentId, Long excludedEmployeeId);
 boolean phoneExists(String phone);
 List<SalaryProfileVO> batchSalaryProfiles(SalaryProfileBatchQuery query);
 PageResult<AttendanceEmployeeCandidateVO> attendanceCandidates(String keyword, List<Long> departmentIds, long page, long pageSize);
 ManagedDepartmentScopeVO managedDepartmentScope();
 record EmployeeChangeLogView(@JsonSerialize(using = ToStringSerializer.class) Long id,String fieldName,String fieldDesc,String oldValue,String newValue,String changeType,@JsonSerialize(using = ToStringSerializer.class) Long operatorId,LocalDateTime createTime) {}
}
