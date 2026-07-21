package com.flowora.hr.modules.employee.service;
import com.flowora.hr.modules.employee.dto.EmployeeListQuery; import com.flowora.hr.modules.employee.vo.EmployeeTaskVO; import org.springframework.web.multipart.MultipartFile;
public interface EmployeeIoService { EmployeeTaskVO createImport(MultipartFile file,String mode); EmployeeTaskVO createExport(EmployeeListQuery query); EmployeeTaskVO task(String taskId,String type); }
