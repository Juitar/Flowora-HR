package com.flowora.hr.modules.employee.service;
import com.flowora.hr.common.result.PageResult; import com.flowora.hr.modules.employee.dto.*; import com.flowora.hr.modules.employee.vo.*;
import com.flowora.hr.modules.organization.integration.EmployeeSummary; import java.time.LocalDateTime; import java.util.*;
public interface EmployeeQueryService {
 EmployeePageVO page(EmployeeListQuery query); EmployeeDetailVO detail(Long id); FieldPermissionsVO editableFields(Long id);
 PageResult<EmployeeChangeLogView> changeLogs(Long id,long page,long pageSize);
 Map<Long,EmployeeSummary> batchSummaries(Collection<Long> ids,LocalDateTime effectiveTime);
 EmployeeLifecycleSnapshot lifecycleSnapshot(Long employeeId);
 boolean phoneExists(String phone);
 List<SalaryProfileVO> batchSalaryProfiles(SalaryProfileBatchQuery query);
 record EmployeeChangeLogView(Long id,String fieldName,String fieldDesc,String oldValue,String newValue,String changeType,Long operatorId,LocalDateTime createTime) {}
}
