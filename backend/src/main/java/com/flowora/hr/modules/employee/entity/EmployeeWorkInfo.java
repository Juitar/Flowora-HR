package com.flowora.hr.modules.employee.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.*;
@Data @TableName("employee_work_info")
public class EmployeeWorkInfo {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private Long employeeId; private Long departmentId; private Long positionId;
 private String jobLevel; private Long directReportId; private String workLocation; private LocalDate effectiveStartDate;
 private LocalDate effectiveEndDate; @Version private Integer version; @TableLogic private Integer isDeleted;
 private LocalDateTime createTime; private LocalDateTime updateTime; private Long creatorId; private Long updaterId;
}
