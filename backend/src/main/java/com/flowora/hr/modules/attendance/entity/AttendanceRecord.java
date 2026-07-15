package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("att_record")
public class AttendanceRecord {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long employeeId;
    private LocalDate workDate;
    private String checkType;
    private LocalDateTime checkTime;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private String deviceId;
    private String status;
    private String abnormalReason;
    @TableLogic private Integer isDeleted;
    private LocalDateTime createTime;
}
