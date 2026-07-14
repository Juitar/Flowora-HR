package com.flowora.hr.modules.employee.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.*;
@Data @TableName("employee_personal_info")
public class EmployeePersonalInfo {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private Long employeeId; private String name; private Integer gender;
 private String phone; private String email; private String idCard; private LocalDate birthday; private String registeredAddress;
 private String currentAddress; private String emergencyContact; private String emergencyPhone; @TableLogic private Integer isDeleted;
 private LocalDateTime createTime; private LocalDateTime updateTime; private Long creatorId; private Long updaterId;
}
