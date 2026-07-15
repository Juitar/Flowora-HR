package com.flowora.hr.modules.employee.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data @TableName("employee_io_task")
public class EmployeeIoTask {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private String taskId; private String taskType; private String mode;
 private String status; private Long operatorId; private String requestId; private Integer totalCount; private Integer successCount;
 private Integer failureCount; private Long sourceAttachmentId; private Long resultAttachmentId; private String errorSummary;
 private LocalDateTime createTime; private LocalDateTime updateTime;
}
