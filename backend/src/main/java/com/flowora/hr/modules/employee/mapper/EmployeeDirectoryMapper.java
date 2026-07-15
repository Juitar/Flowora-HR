package com.flowora.hr.modules.employee.mapper;

import com.flowora.hr.modules.employee.service.EmployeeDirectoryService.ApprovalCandidate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface EmployeeDirectoryMapper {
    @Select("""
            SELECT manager_user.id AS user_id,
                   manager.id AS employee_id,
                   manager_user.real_name AS display_name
            FROM employee_work_info work
            JOIN employee manager ON manager.id = work.direct_report_id
                                 AND manager.is_deleted = 0
            JOIN sys_user manager_user ON manager_user.employee_id = manager.id
                                      AND manager_user.is_deleted = 0
                                      AND manager_user.status = 'ACTIVE'
            WHERE work.employee_id = #{employeeId}
              AND work.is_deleted = 0
              AND (work.effective_end_date IS NULL OR work.effective_end_date >= CURRENT_DATE)
            LIMIT 1
            """)
    ApprovalCandidate selectDirectManager(@Param("employeeId") Long employeeId);
}
