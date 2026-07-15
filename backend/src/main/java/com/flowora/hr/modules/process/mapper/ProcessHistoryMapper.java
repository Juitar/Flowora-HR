package com.flowora.hr.modules.process.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.process.entity.ProcessHistory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface ProcessHistoryMapper extends BaseMapper<ProcessHistory> {
    @Select("SELECT * FROM process_history WHERE request_id=#{requestId} LIMIT 1")
    ProcessHistory selectByRequestId(@Param("requestId") String requestId);

    @Select("SELECT * FROM process_history WHERE instance_id=#{instanceId} ORDER BY create_time,id")
    List<ProcessHistory> selectByInstanceId(@Param("instanceId") Long instanceId);

    @Select("SELECT COUNT(*) FROM process_history WHERE task_id=#{taskId} AND action='URGE'")
    long countUrgesByTaskId(@Param("taskId") Long taskId);

    @Select("SELECT * FROM process_history WHERE task_id=#{taskId} AND action='URGE' ORDER BY create_time DESC,id DESC LIMIT 1")
    ProcessHistory selectLastUrgeByTaskId(@Param("taskId") Long taskId);
}
