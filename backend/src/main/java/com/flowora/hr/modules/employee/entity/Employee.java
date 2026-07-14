package com.flowora.hr.modules.employee.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.*;
@Data @TableName("employee")
public class Employee {
 @TableId(type=IdType.ASSIGN_ID) private Long id;
 private String employeeNo; private Long userId; private String accountStatus; private Integer status;
 private LocalDate hireDate; private Integer hireType; private LocalDate resignDate;
 @Version private Integer version; @TableLogic private Integer isDeleted;
 private LocalDateTime createTime; private LocalDateTime updateTime; private Long creatorId; private Long updaterId;
}
