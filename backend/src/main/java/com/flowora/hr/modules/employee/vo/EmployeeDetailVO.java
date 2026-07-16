package com.flowora.hr.modules.employee.vo;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.math.BigDecimal; import java.time.LocalDate;
public record EmployeeDetailVO(@JsonSerialize(using = ToStringSerializer.class) Long id,String employeeNo,@JsonSerialize(using = ToStringSerializer.class) Long userId,String accountStatus,Integer status,LocalDate hireDate,
 Integer hireType,Integer version,PersonalInfo personalInfo,WorkInfo workInfo,SalaryInfo salaryInfo) {
 public record PersonalInfo(String name,Integer gender,String phone,String email,String idCard,LocalDate birthday,String registeredAddress,
  String currentAddress,String emergencyContact,String emergencyPhone) {}
 public record WorkInfo(@JsonSerialize(using = ToStringSerializer.class) Long departmentId,@JsonSerialize(using = ToStringSerializer.class) Long positionId,String jobLevel,@JsonSerialize(using = ToStringSerializer.class) Long directReportId,String workLocation,LocalDate effectiveStartDate) {}
 public record SalaryInfo(Integer contractType,LocalDate contractExpireDate,BigDecimal probationRatio,@JsonSerialize(using = ToStringSerializer.class) Long salaryAccountId,BigDecimal baseSalary,
  BigDecimal positionAllowance,BigDecimal performanceBase,String bankAccount,String bankName) {}
}
