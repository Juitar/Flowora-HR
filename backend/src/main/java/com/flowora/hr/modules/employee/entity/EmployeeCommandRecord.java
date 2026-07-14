package com.flowora.hr.modules.employee.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data @TableName("employee_command_record")
public class EmployeeCommandRecord {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private String requestId; private String commandType; private String processId;
 private String changeType; private Long employeeId; private String status; private String resultJson; private Integer errorCode;
 private LocalDateTime createTime; private LocalDateTime updateTime;
}
