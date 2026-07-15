package com.flowora.hr.modules.attendance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@TableName("att_employee_shift_calendar")
public class EmployeeShiftCalendar {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long employeeId;
    private LocalDate shiftDate;
    private Long attendanceGroupId;
    private String shiftType;
    private LocalTime onDutyTime;
    private LocalTime offDutyTime;
    private String status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Long creatorId;
    private Long updaterId;
}
