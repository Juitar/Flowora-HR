package com.flowora.hr.modules.employee.vo;
import com.fasterxml.jackson.databind.annotation.JsonSerialize; import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data; import java.time.LocalDate;
@Data public class EmployeeListItemVO {
 @JsonSerialize(using = ToStringSerializer.class) private Long id; private String employeeNo; private String name; @JsonSerialize(using = ToStringSerializer.class) private Long departmentId; private String departmentName;
 @JsonSerialize(using = ToStringSerializer.class) private Long positionId; private String positionName; private String jobLevel; private Integer status; private LocalDate hireDate; private String phone;
}
