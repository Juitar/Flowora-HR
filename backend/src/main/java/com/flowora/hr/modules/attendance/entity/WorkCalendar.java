package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("att_work_calendar")
public class WorkCalendar {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private LocalDate calendarDate;
    private String dayType;
    private String holidayName;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Long creatorId;
    private Long updaterId;
}
