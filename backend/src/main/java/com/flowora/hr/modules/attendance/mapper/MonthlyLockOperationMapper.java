package com.flowora.hr.modules.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.attendance.entity.MonthlyLockOperation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;

@Mapper
public interface MonthlyLockOperationMapper extends BaseMapper<MonthlyLockOperation> {
    @Insert("""
            INSERT IGNORE INTO att_monthly_lock_operation
                (id, request_id, employee_id, summary_month, salary_batch_id, operation_type, processed_time)
            VALUES
                (#{id}, #{requestId}, #{employeeId}, #{summaryMonth}, #{salaryBatchId}, #{operationType}, #{processedTime})
            """)
    int insertIgnore(MonthlyLockOperation operation);
}
