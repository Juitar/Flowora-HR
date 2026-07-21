package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("att_leave_balance")
public class LeaveBalance {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long employeeId;
    private String leaveType;
    private Integer year;
    private BigDecimal totalHours;
    private BigDecimal usedHours;
    private BigDecimal frozenHours;
    private BigDecimal remainingHours;
    @Version private Integer version;
    private LocalDateTime updateTime;
}
