package com.flowora.hr.modules.employee.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface EmployeeDirectoryMapper {
    @Select("""
            SELECT manager.id
            FROM employee_work_info work
            JOIN employee manager ON manager.id = work.direct_report_id
                                 AND manager.is_deleted = 0
            WHERE work.employee_id = #{employeeId}
              AND work.is_deleted = 0
              AND (work.effective_end_date IS NULL OR work.effective_end_date >= CURRENT_DATE)
            LIMIT 1
            """)
    Long selectDirectManagerEmployeeId(@Param("employeeId") Long employeeId);

    @Select("""
            SELECT work.department_id
            FROM employee_work_info work
            WHERE work.employee_id = #{employeeId}
              AND work.is_deleted = 0
              AND (work.effective_end_date IS NULL OR work.effective_end_date >= CURRENT_DATE)
            LIMIT 1
            """)
    Long selectCurrentDepartmentId(@Param("employeeId") Long employeeId);
}
