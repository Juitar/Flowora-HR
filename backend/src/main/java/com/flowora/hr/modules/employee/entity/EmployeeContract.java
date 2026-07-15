package com.flowora.hr.modules.employee.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.Data; import java.time.*;
@Data @TableName("employee_contract") public class EmployeeContract {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private Long employeeId; private String contractNo; private Integer contractType;
 private LocalDate startDate; private LocalDate endDate; private LocalDate signDate; private Integer isRenewal; private Long attachmentId;
 @TableLogic private Integer isDeleted; private LocalDateTime createTime; private LocalDateTime updateTime; private Long creatorId; private Long updaterId;
}
