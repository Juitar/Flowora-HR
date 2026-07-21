package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("att_repair_request")
public class RepairRequest {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long employeeId;
    private LocalDate workDate;
    private String checkType;
    private LocalDateTime repairTime;
    private String repairMonth;
    private String reason;
    private String requestId;
    private String businessCode;
    private Long processInstanceId;
    private String approvalStatus;
    private LocalDateTime submitTime;
    private LocalDateTime approveTime;
    @TableLogic private Integer isDeleted;
}
