package com.flowora.hr.modules.employee.vo;
import java.math.BigDecimal; import java.time.LocalDate;
public record EmployeeDetailVO(Long id,String employeeNo,Long userId,String accountStatus,Integer status,LocalDate hireDate,
 Integer hireType,Integer version,PersonalInfo personalInfo,WorkInfo workInfo,SalaryInfo salaryInfo) {
 public record PersonalInfo(String name,Integer gender,String phone,String email,String idCard,LocalDate birthday,String registeredAddress,
  String currentAddress,String emergencyContact,String emergencyPhone) {}
 public record WorkInfo(Long departmentId,Long positionId,String jobLevel,Long directReportId,String workLocation,LocalDate effectiveStartDate) {}
 public record SalaryInfo(Integer contractType,LocalDate contractExpireDate,BigDecimal probationRatio,Long salaryAccountId,BigDecimal baseSalary,
  BigDecimal positionAllowance,BigDecimal performanceBase,String bankAccount,String bankName) {}
}
