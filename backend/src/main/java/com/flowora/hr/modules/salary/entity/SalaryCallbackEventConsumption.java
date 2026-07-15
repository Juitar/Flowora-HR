package com.flowora.hr.modules.salary.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sal_callback_event_consumption")
public class SalaryCallbackEventConsumption {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private String eventId;
    private Long processInstanceId;
    private Long batchId;
    private LocalDateTime processedTime;
}
