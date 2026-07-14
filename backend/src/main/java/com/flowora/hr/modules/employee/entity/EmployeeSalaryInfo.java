package com.flowora.hr.modules.employee.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.*;
@Data @TableName("employee_salary_info")
public class EmployeeSalaryInfo {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private Long employeeId; private Integer contractType; private LocalDate contractExpireDate;
 private BigDecimal probationRatio; private Long salaryAccountId; private BigDecimal baseSalary; private BigDecimal positionAllowance;
 private BigDecimal performanceBase; private BigDecimal socialSecurityBase; private BigDecimal socialSecurityRate;
 private BigDecimal housingFundBase; private BigDecimal housingFundRate; private String bankAccount; private String bankName;
 private LocalDate effectiveStartDate; private LocalDate effectiveEndDate; @Version private Integer version; @TableLogic private Integer isDeleted;
 private LocalDateTime createTime; private LocalDateTime updateTime; private Long creatorId; private Long updaterId;
}
