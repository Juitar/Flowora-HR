package com.flowora.hr.modules.report.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface ReportExportTaskMapper extends BaseMapper<ReportExportTask> {
    @Insert("""
            INSERT INTO rpt_export_task
                (id, report_type, requester_id, request_id, query_params, status,
                 creator_id, updater_id)
            VALUES
                (#{id}, #{reportType}, #{requesterId}, #{requestId}, #{queryParams}, 'PENDING',
                 #{creatorId}, #{updaterId})
            ON DUPLICATE KEY UPDATE id = id
            """)
    int insertIdempotent(ReportExportTask task);

    @Update("""
            UPDATE rpt_export_task
            SET status = 'RUNNING', start_time = #{startTime}, finish_time = NULL,
                file_id = NULL, error_code = NULL, error_message = NULL, expire_time = NULL
            WHERE id = #{id} AND status = #{expectedStatus} AND is_deleted = 0
            """)
    int begin(@Param("id") Long id, @Param("expectedStatus") String expectedStatus,
              @Param("startTime") LocalDateTime startTime);

    @Update("""
            UPDATE rpt_export_task
            SET status = 'SUCCESS', file_id = #{fileId}, finish_time = #{finishTime},
                expire_time = #{expireTime}, error_code = NULL, error_message = NULL
            WHERE id = #{id} AND status = 'RUNNING' AND is_deleted = 0
            """)
    int complete(@Param("id") Long id, @Param("fileId") Long fileId,
                 @Param("finishTime") LocalDateTime finishTime,
                 @Param("expireTime") LocalDateTime expireTime);

    @Update("""
            UPDATE rpt_export_task
            SET status = 'FAILED', file_id = NULL, finish_time = #{finishTime},
                expire_time = NULL, error_code = #{errorCode}, error_message = #{errorMessage}
            WHERE id = #{id} AND status = 'RUNNING' AND is_deleted = 0
            """)
    int fail(@Param("id") Long id, @Param("errorCode") String errorCode,
             @Param("errorMessage") String errorMessage,
             @Param("finishTime") LocalDateTime finishTime);

    @Update("""
            UPDATE rpt_export_task
            SET status = 'PENDING', start_time = NULL, finish_time = NULL,
                file_id = NULL, error_code = NULL, error_message = NULL, expire_time = NULL
            WHERE id = #{id} AND status = 'FAILED' AND is_deleted = 0
            """)
    int retryPending(@Param("id") Long id);

    @Update("""
            UPDATE rpt_export_task
            SET status = 'FAILED', finish_time = #{finishTime}, expire_time = NULL,
                error_code = 'REPORT_EXPORT_TIMEOUT', error_message = '报表导出执行超时，请重试'
            WHERE status = 'RUNNING' AND start_time <= #{deadline} AND is_deleted = 0
            """)
    int failTimedOutRunning(@Param("deadline") LocalDateTime deadline,
                            @Param("finishTime") LocalDateTime finishTime);

    @Update("""
            UPDATE rpt_export_task
            SET status = 'EXPIRED'
            WHERE id = #{id} AND status = 'SUCCESS' AND expire_time <= #{now} AND is_deleted = 0
            """)
    int expire(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Update("""
            UPDATE rpt_export_task
            SET status = 'EXPIRED'
            WHERE status = 'SUCCESS' AND expire_time <= #{now} AND is_deleted = 0
            """)
    int expireDue(@Param("now") LocalDateTime now);
}
