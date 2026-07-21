package com.flowora.hr.modules.employee.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.Data; import java.time.*;
@Data @TableName("employee_work_history") public class EmployeeWorkHistory {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private Long employeeId; private Long oldDeptId; private Long newDeptId;
 private Long oldPositionId; private Long newPositionId; private String oldJobLevel; private String newJobLevel; private Long oldReportId;
 private Long newReportId; private String changeType; private String changeReason; private LocalDate effectiveDate; private Long operatorId; private LocalDateTime createTime;
}
