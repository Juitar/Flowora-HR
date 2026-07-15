package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("att_overtime_request")
public class OvertimeRequest {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long employeeId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal durationHours;
    private String convertType;
    private String reason;
    private String requestId;
    private String businessCode;
    private Long processInstanceId;
    private String approvalStatus;
    private LocalDateTime submitTime;
    private LocalDateTime approveTime;
    @TableLogic private Integer isDeleted;
}
