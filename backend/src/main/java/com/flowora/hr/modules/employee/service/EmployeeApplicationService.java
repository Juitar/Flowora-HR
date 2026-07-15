package com.flowora.hr.modules.employee.service;
import com.flowora.hr.modules.employee.dto.*; import com.flowora.hr.modules.employee.vo.*;
public interface EmployeeApplicationService {
 EmployeeCreationResult createEmployee(CreateEmployeeCommand command); LifecycleChangeResult applyLifecycleChange(EmployeeLifecycleChangeCommand command);
 EmployeeNoResult reserveEmployeeNo(EmployeeNoCommand command);
 EmployeeNoResult confirmEmployeeNo(EmployeeNoCommand command);
 EmployeeNoResult releaseEmployeeNo(EmployeeNoCommand command);
 void syncAccount(EmployeeAccountSyncCommand command);
 UpdateEmployeeResult update(Long id,UpdateEmployeeRequest request);
 UpdateEmployeeResult updateSelf(Long id,UpdateEmployeeRequest request);
 UpdateEmployeeResult updatePhone(Long id,UpdatePhoneRequest request);
}
