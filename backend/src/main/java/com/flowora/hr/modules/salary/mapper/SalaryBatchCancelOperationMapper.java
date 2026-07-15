package com.flowora.hr.modules.salary.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.salary.entity.SalaryBatchCancelOperation;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SalaryBatchCancelOperationMapper extends BaseMapper<SalaryBatchCancelOperation> {
    @Insert("""
            INSERT IGNORE INTO sal_batch_cancel_operation
                (id, request_id, batch_id, expected_version, operator_id, reason, processed_time)
            VALUES
                (#{id}, #{requestId}, #{batchId}, #{expectedVersion}, #{operatorId}, #{reason}, #{processedTime})
            """)
    int insertIgnore(SalaryBatchCancelOperation operation);
}
