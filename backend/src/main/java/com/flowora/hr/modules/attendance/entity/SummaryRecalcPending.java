package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalDate;

@Data
@TableName("att_summary_recalc_pending")
public class SummaryRecalcPending {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private String eventId;
    private String businessType;
    private Long businessId;
    private Long employeeId;
    private String summaryMonth;
    private LocalDate affectedStartDate;
    private LocalDate affectedEndDate;
    private String reason;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime resolvedTime;
}
