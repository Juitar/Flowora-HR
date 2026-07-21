package com.flowora.hr.modules.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.attendance.entity.DailySummary;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DailySummaryMapper extends BaseMapper<DailySummary> {
    @Insert("""
            INSERT INTO att_daily_summary (
                id, employee_id, work_date, on_duty_time, off_duty_time, late_minutes,
                early_leave_minutes, absence_hours, leave_hours, overtime_hours,
                attendance_result, calc_time
            ) VALUES (
                #{id}, #{employeeId}, #{workDate}, #{onDutyTime}, #{offDutyTime}, #{lateMinutes},
                #{earlyLeaveMinutes}, #{absenceHours}, #{leaveHours}, #{overtimeHours},
                #{attendanceResult}, #{calcTime}
            ) ON DUPLICATE KEY UPDATE
                on_duty_time = VALUES(on_duty_time),
                off_duty_time = VALUES(off_duty_time),
                late_minutes = VALUES(late_minutes),
                early_leave_minutes = VALUES(early_leave_minutes),
                absence_hours = VALUES(absence_hours),
                leave_hours = VALUES(leave_hours),
                overtime_hours = VALUES(overtime_hours),
                attendance_result = VALUES(attendance_result),
                calc_time = VALUES(calc_time)
            """)
    int upsert(DailySummary summary);

    @Select("""
            SELECT id, employee_id, work_date, on_duty_time, off_duty_time, late_minutes,
                   early_leave_minutes, absence_hours, leave_hours, overtime_hours,
                   attendance_result, calc_time
            FROM att_daily_summary
            WHERE employee_id = #{employeeId} AND work_date = #{workDate}
            FOR UPDATE
            """)
    DailySummary selectByEmployeeAndWorkDateForUpdate(Long employeeId, java.time.LocalDate workDate);
}
