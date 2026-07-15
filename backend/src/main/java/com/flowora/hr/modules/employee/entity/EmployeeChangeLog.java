package com.flowora.hr.modules.employee.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data @TableName("employee_change_log")
public class EmployeeChangeLog {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private Long employeeId; private String fieldName; private String fieldDesc;
 private String oldValue; private String newValue; private String changeType; private Long operatorId; private String remark; private LocalDateTime createTime;
}
