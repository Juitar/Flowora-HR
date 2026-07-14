package com.flowora.hr.modules.employee.service;
import com.flowora.hr.modules.employee.dto.*; import com.flowora.hr.modules.employee.vo.*;
public interface EmployeeApplicationService {
 EmployeeCreationResult createEmployee(CreateEmployeeCommand command); LifecycleChangeResult applyLifecycleChange(EmployeeLifecycleChangeCommand command);
 UpdateEmployeeResult update(Long id,UpdateEmployeeRequest request); UpdateEmployeeResult updatePhone(Long id,UpdatePhoneRequest request);
}
