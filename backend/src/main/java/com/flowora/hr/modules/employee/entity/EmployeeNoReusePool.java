package com.flowora.hr.modules.employee.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data @TableName("employee_no_reuse_pool")
public class EmployeeNoReusePool {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private String employeeNo; private Integer year; private String deptCode;
 private Long sourceEmployeeId; private Long usedEmployeeId; private Integer status; private LocalDateTime releaseTime;
 private LocalDateTime usedTime; private LocalDateTime createTime; private LocalDateTime updateTime; private Long creatorId; private Long updaterId;
}
