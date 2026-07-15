package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("att_leave_request")
public class LeaveRequest {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long employeeId;
    private String leaveType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal durationHours;
    private String reason;
    private Long attachmentId;
    private String requestId;
    private String businessCode;
    private Long processInstanceId;
    private String approvalStatus;
    private LocalDateTime submitTime;
    private LocalDateTime approveTime;
    @TableLogic private Integer isDeleted;
}
