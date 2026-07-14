package com.flowora.hr.modules.employee.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper; import com.flowora.hr.modules.employee.entity.EmployeeNoReusePool; import org.apache.ibatis.annotations.*;
@Mapper public interface EmployeeNoReusePoolMapper extends BaseMapper<EmployeeNoReusePool> {
 @Select("SELECT * FROM employee_no_reuse_pool WHERE year=#{year} AND dept_code=#{deptCode} AND status=0 ORDER BY employee_no LIMIT 1 FOR UPDATE")
 EmployeeNoReusePool selectAvailableForUpdate(@Param("year") int year,@Param("deptCode") String deptCode);
}
