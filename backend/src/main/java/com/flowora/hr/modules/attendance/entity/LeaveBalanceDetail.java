package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("att_leave_balance_detail")
public class LeaveBalanceDetail {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long employeeId;
    private String leaveType;
    private Integer balanceYear;
    private String sourceType;
    private Long sourceId;
    private BigDecimal grantHours;
    private BigDecimal usedHours;
    private BigDecimal frozenHours;
    private BigDecimal remainingHours;
    private LocalDateTime expireTime;
    private String status;
    private LocalDateTime createTime;
}
