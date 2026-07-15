package com.flowora.hr.modules.salary.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.salary.entity.Payslip;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface PayslipMapper extends BaseMapper<Payslip> {
    @Update("""
            UPDATE sal_payslip
            SET first_read_time = #{readTime}, publish_status = 'READ'
            WHERE id = #{id} AND employee_id = #{employeeId} AND first_read_time IS NULL
              AND publish_status IN ('PUBLISHED', 'READ') AND is_deleted = 0
            """)
    int markFirstRead(@Param("id") Long id, @Param("employeeId") Long employeeId,
                      @Param("readTime") LocalDateTime readTime);
}
