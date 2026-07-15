package com.flowora.hr.modules.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface MonthlySummaryMapper extends BaseMapper<MonthlySummary> {
    @Update("""
            UPDATE att_monthly_summary
            SET status = 'LOCKED', locked_by_salary_batch_id = #{salaryBatchId}, lock_time = #{lockTime}
            WHERE id = #{id} AND status = 'CONFIRMED' AND locked_by_salary_batch_id IS NULL
            """)
    int lockConfirmed(@Param("id") Long id, @Param("salaryBatchId") Long salaryBatchId,
                      @Param("lockTime") java.time.LocalDateTime lockTime);

    @Update("""
            UPDATE att_monthly_summary
            SET status = 'CONFIRMED', locked_by_salary_batch_id = NULL, lock_time = NULL
            WHERE id = #{id} AND status = 'LOCKED' AND locked_by_salary_batch_id = #{salaryBatchId}
            """)
    int unlockOwned(@Param("id") Long id, @Param("salaryBatchId") Long salaryBatchId);
}
