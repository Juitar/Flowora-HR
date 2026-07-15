package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@TableName("att_attendance_group")
public class AttendanceGroup {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private String groupName;
    private String workType;
    private LocalTime workStartTime;
    private LocalTime workEndTime;
    private LocalTime checkinStartTime;
    private LocalTime checkoutEndTime;
    private Integer flexibleMinutes;
    private Integer lateThresholdMinutes;
    private Integer earlyLeaveThresholdMinutes;
    private Boolean needGps;
    private String status;
    @TableLogic private Integer isDeleted;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Long creatorId;
    private Long updaterId;
}
