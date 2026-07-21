package com.flowora.hr.modules.employee.service;
import com.flowora.hr.modules.employee.dto.EmployeeNoCommand; import com.flowora.hr.modules.employee.vo.EmployeeNoResult;
public interface EmployeeNumberService { EmployeeNoResult execute(EmployeeNoCommand command); }
