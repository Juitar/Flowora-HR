package com.flowora.hr.modules.process.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.process.entity.ProcessTaskCandidate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ProcessTaskCandidateMapper extends BaseMapper<ProcessTaskCandidate> {
    @Select("SELECT COUNT(*) FROM process_task_candidate WHERE task_id=#{taskId} AND candidate_user_id=#{userId}")
    long countByTaskAndUser(@Param("taskId") Long taskId, @Param("userId") Long userId);

    @Select("SELECT candidate_user_id FROM process_task_candidate WHERE task_id=#{taskId} ORDER BY id")
    List<Long> selectUserIdsByTaskId(@Param("taskId") Long taskId);

    @Select("SELECT * FROM process_task_candidate WHERE task_id=#{taskId} ORDER BY id")
    List<ProcessTaskCandidate> selectByTaskId(@Param("taskId") Long taskId);
}
