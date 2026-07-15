package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("att_callback_event_consumption")
public class AttendanceCallbackEventConsumption {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private String eventId;
    private Long processInstanceId;
    private String businessType;
    private Long businessId;
    private LocalDateTime processedTime;
}
