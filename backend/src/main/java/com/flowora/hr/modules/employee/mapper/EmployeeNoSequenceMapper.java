package com.flowora.hr.modules.employee.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper; import com.flowora.hr.modules.employee.entity.EmployeeNoSequence; import org.apache.ibatis.annotations.*;
@Mapper public interface EmployeeNoSequenceMapper extends BaseMapper<EmployeeNoSequence> {
 @Select("SELECT * FROM employee_no_sequence WHERE year=#{year} AND dept_code=#{deptCode} FOR UPDATE")
 EmployeeNoSequence selectForUpdate(@Param("year") int year,@Param("deptCode") String deptCode);
}
