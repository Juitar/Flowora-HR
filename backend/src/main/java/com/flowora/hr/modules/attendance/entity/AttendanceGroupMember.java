package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("att_group_member")
public class AttendanceGroupMember {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long groupId;
    private Long employeeId;
    private LocalDate effectiveStartDate;
    private LocalDate effectiveEndDate;
    @TableLogic private Integer isDeleted;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
