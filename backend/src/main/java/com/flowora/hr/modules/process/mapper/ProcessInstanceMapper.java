package com.flowora.hr.modules.process.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ProcessInstanceMapper extends BaseMapper<ProcessInstance> {
    @Select("SELECT * FROM process_instance WHERE business_module=#{module} AND business_id=#{businessId} AND submit_round=#{submitRound} AND is_deleted=0 LIMIT 1")
    ProcessInstance selectByBusiness(@Param("module") String module, @Param("businessId") Long businessId,
                                     @Param("submitRound") Integer submitRound);

    @Select("""
            <script>
            SELECT * FROM process_instance
            WHERE applicant_user_id=#{userId} AND is_deleted=0
            <if test='processType != null'>AND process_type=#{processType}</if>
            <if test='status != null'>AND status=#{status}</if>
            <if test='keyword != null'>AND title LIKE CONCAT('%', #{keyword}, '%')</if>
            <if test='submittedFrom != null'>AND submitted_at&gt;=#{submittedFrom}</if>
            <if test='submittedBefore != null'>AND submitted_at&lt;#{submittedBefore}</if>
            ORDER BY submitted_at DESC LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<ProcessInstance> selectMy(@Param("userId") Long userId,
                                   @Param("processType") String processType,
                                   @Param("status") String status,
                                   @Param("keyword") String keyword,
                                   @Param("submittedFrom") LocalDateTime submittedFrom,
                                   @Param("submittedBefore") LocalDateTime submittedBefore,
                                   @Param("offset") long offset, @Param("limit") long limit);

    @Select("""
            <script>
            SELECT COUNT(*) FROM process_instance
            WHERE applicant_user_id=#{userId} AND is_deleted=0
            <if test='processType != null'>AND process_type=#{processType}</if>
            <if test='status != null'>AND status=#{status}</if>
            <if test='keyword != null'>AND title LIKE CONCAT('%', #{keyword}, '%')</if>
            <if test='submittedFrom != null'>AND submitted_at&gt;=#{submittedFrom}</if>
            <if test='submittedBefore != null'>AND submitted_at&lt;#{submittedBefore}</if>
            </script>
            """)
    long countMy(@Param("userId") Long userId,
                 @Param("processType") String processType,
                 @Param("status") String status,
                 @Param("keyword") String keyword,
                 @Param("submittedFrom") LocalDateTime submittedFrom,
                 @Param("submittedBefore") LocalDateTime submittedBefore);

    @Select("""
            SELECT COUNT(*) AS total,
                   COALESCE(SUM(status='RUNNING'), 0) AS running_count,
                   COALESCE(SUM(status='APPROVED'), 0) AS approved_count,
                   COALESCE(SUM(status='REJECTED'), 0) AS rejected_count,
                   COALESCE(SUM(status='CANCELLED'), 0) AS cancelled_count,
                   COALESCE(SUM(status='TERMINATED'), 0) AS terminated_count
            FROM process_instance
            WHERE applicant_user_id=#{userId} AND is_deleted=0
              AND submitted_at>=#{startAt} AND submitted_at<#{endAt}
            """)
    ProcessStatisticsAggregateRow summarizeMySubmitted(@Param("userId") Long userId,
                                                        @Param("startAt") LocalDateTime startAt,
                                                        @Param("endAt") LocalDateTime endAt);

    @Select("""
            SELECT COUNT(*) FROM process_instance
            WHERE applicant_user_id=#{userId} AND is_deleted=0
              AND completed_at>=#{startAt} AND completed_at<#{endAt}
            """)
    long countMyCompletedInRange(@Param("userId") Long userId,
                                 @Param("startAt") LocalDateTime startAt,
                                 @Param("endAt") LocalDateTime endAt);

    @Select("""
            SELECT process_type AS processType, COUNT(*) AS total
            FROM process_instance
            WHERE applicant_user_id=#{userId} AND is_deleted=0
              AND submitted_at>=#{startAt} AND submitted_at<#{endAt}
            GROUP BY process_type
            ORDER BY total DESC, process_type
            """)
    List<ProcessStatisticsCategoryRow> countMySubmittedByProcessType(@Param("userId") Long userId,
                                                                     @Param("startAt") LocalDateTime startAt,
                                                                     @Param("endAt") LocalDateTime endAt);

    @Select("""
            SELECT DATE(submitted_at) AS statisticDate,
                   COUNT(*) AS submittedInstances
            FROM process_instance
            WHERE applicant_user_id=#{userId} AND is_deleted=0
              AND submitted_at>=#{startAt} AND submitted_at<#{endAt}
            GROUP BY DATE(submitted_at)
            ORDER BY statisticDate
            """)
    List<ProcessStatisticsTrendRow> trendMySubmitted(@Param("userId") Long userId,
                                                      @Param("startAt") LocalDateTime startAt,
                                                      @Param("endAt") LocalDateTime endAt);

    @Update("UPDATE process_instance SET version=version+1, update_time=NOW() WHERE id=#{id} AND status='RUNNING' AND version=#{version}")
    int advance(@Param("id") Long id, @Param("version") int version);

    @Update("UPDATE process_instance SET status=#{toStatus}, version=version+1, completed_at=NOW(), update_time=NOW() WHERE id=#{id} AND status=#{fromStatus} AND version=#{version}")
    int transition(@Param("id") Long id, @Param("fromStatus") String fromStatus,
                   @Param("toStatus") String toStatus, @Param("version") int version);
}
