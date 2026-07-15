package com.flowora.hr.modules.employee.vo;
import lombok.Data; import java.time.LocalDate;
@Data public class EmployeeListItemVO {
 private Long id; private String employeeNo; private String name; private Long departmentId; private String departmentName;
 private Long positionId; private String positionName; private String jobLevel; private Integer status; private LocalDate hireDate; private String phone;
}
