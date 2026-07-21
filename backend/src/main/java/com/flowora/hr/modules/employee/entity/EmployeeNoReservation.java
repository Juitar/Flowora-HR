package com.flowora.hr.modules.employee.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data @TableName("employee_no_reservation")
public class EmployeeNoReservation {
 @TableId(type=IdType.ASSIGN_ID) private Long id; private String reservationId; private String requestId; private String employeeNo;
 private Integer entryYear; private String deptCode; private String sourceType; private Long sourceId; private Long employeeId;
 private String status; private LocalDateTime expiresAt; private LocalDateTime createTime; private LocalDateTime updateTime;
}
