package com.flowora.hr.modules.employee.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.Data; import java.math.BigDecimal; import java.time.*;
@Data @TableName("employee_salary_history") public class EmployeeSalaryHistory {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private Long employeeId; private BigDecimal oldBaseSalary; private BigDecimal newBaseSalary;
 private Long oldSalaryAccountId; private Long newSalaryAccountId; private String changeReason; private LocalDate effectiveDate; private Long operatorId; private LocalDateTime createTime;
}
