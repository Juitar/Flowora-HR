package com.flowora.hr.modules.employee.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data @TableName("employee_no_sequence")
public class EmployeeNoSequence {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private Integer year; private String deptCode; private Integer currentSeq;
 @Version private Integer version; private LocalDateTime createTime; private LocalDateTime updateTime;
}
