package com.flowora.hr.modules.process.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.process.entity.ProcessTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ProcessTaskMapper extends BaseMapper<ProcessTask> {
    @Select("SELECT * FROM process_task WHERE instance_id=#{instanceId} ORDER BY create_time DESC,id DESC LIMIT 1")
    ProcessTask selectCurrentByInstance(@Param("instanceId") Long instanceId);

    @Select("SELECT * FROM process_task WHERE id=#{taskId} FOR UPDATE")
    ProcessTask selectByIdForUpdate(@Param("taskId") Long taskId);

    @Select("""
            SELECT t.id FROM process_task t
            JOIN process_instance i ON i.id=t.instance_id
            WHERE t.status='PENDING'
              AND t.due_time IS NOT NULL
              AND t.due_time<=#{dueAt}
              AND i.status='RUNNING'
              AND i.is_deleted=0
            ORDER BY t.due_time,t.id
            LIMIT #{limit}
            """)
    List<Long> selectDueTaskIds(@Param("dueAt") java.time.LocalDateTime dueAt,
                                @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM process_task WHERE instance_id=#{instanceId} AND assignee_user_id=#{userId}")
    long countByInstanceAndAssignee(@Param("instanceId") Long instanceId, @Param("userId") Long userId);

    @Select("""
            <script>
            SELECT t.* FROM process_task t JOIN process_instance i ON i.id=t.instance_id
            WHERE (t.assignee_user_id=#{userId} OR (t.assignee_user_id IS NULL AND EXISTS (
                SELECT 1 FROM process_task_candidate c
                WHERE c.task_id=t.id AND c.candidate_user_id=#{userId}
            ))) AND t.status IN ('PENDING','ESCALATED') AND i.is_deleted=0
            <if test='processType != null'>AND i.process_type=#{processType}</if>
            <if test='keyword != null'>AND i.title LIKE CONCAT('%', #{keyword}, '%')</if>
            <if test='submittedFrom != null'>AND i.submitted_at&gt;=#{submittedFrom}</if>
            <if test='submittedBefore != null'>AND i.submitted_at&lt;#{submittedBefore}</if>
            ORDER BY t.create_time DESC LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<ProcessTask> selectPending(@Param("userId") Long userId,
                                    @Param("processType") String processType,
                                    @Param("keyword") String keyword,
                                    @Param("submittedFrom") LocalDateTime submittedFrom,
                                    @Param("submittedBefore") LocalDateTime submittedBefore,
                                    @Param("offset") long offset, @Param("limit") long limit);

    @Select("""
            <script>
            SELECT COUNT(*) FROM process_task t JOIN process_instance i ON i.id=t.instance_id
            WHERE (t.assignee_user_id=#{userId} OR (t.assignee_user_id IS NULL AND EXISTS (
                SELECT 1 FROM process_task_candidate c
                WHERE c.task_id=t.id AND c.candidate_user_id=#{userId}
            ))) AND t.status IN ('PENDING','ESCALATED') AND i.is_deleted=0
            <if test='processType != null'>AND i.process_type=#{processType}</if>
            <if test='keyword != null'>AND i.title LIKE CONCAT('%', #{keyword}, '%')</if>
            <if test='submittedFrom != null'>AND i.submitted_at&gt;=#{submittedFrom}</if>
            <if test='submittedBefore != null'>AND i.submitted_at&lt;#{submittedBefore}</if>
            </script>
            """)
    long countPending(@Param("userId") Long userId,
                      @Param("processType") String processType,
                      @Param("keyword") String keyword,
                      @Param("submittedFrom") LocalDateTime submittedFrom,
                      @Param("submittedBefore") LocalDateTime submittedBefore);

    @Select("""
            <script>
            SELECT t.* FROM process_task t JOIN process_instance i ON i.id=t.instance_id
            WHERE t.assignee_user_id=#{userId} AND t.status NOT IN ('PENDING','ESCALATED') AND i.is_deleted=0
            <if test='processType != null'>AND i.process_type=#{processType}</if>
            <if test='status != null'>AND t.status=#{status}</if>
            <if test='keyword != null'>AND i.title LIKE CONCAT('%', #{keyword}, '%')</if>
            <if test='submittedFrom != null'>AND i.submitted_at&gt;=#{submittedFrom}</if>
            <if test='submittedBefore != null'>AND i.submitted_at&lt;#{submittedBefore}</if>
            ORDER BY t.handled_at DESC LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<ProcessTask> selectCompleted(@Param("userId") Long userId,
                                      @Param("processType") String processType,
                                      @Param("status") String status,
                                      @Param("keyword") String keyword,
                                      @Param("submittedFrom") LocalDateTime submittedFrom,
                                      @Param("submittedBefore") LocalDateTime submittedBefore,
                                      @Param("offset") long offset, @Param("limit") long limit);

    @Select("""
            <script>
            SELECT COUNT(*) FROM process_task t JOIN process_instance i ON i.id=t.instance_id
            WHERE t.assignee_user_id=#{userId} AND t.status NOT IN ('PENDING','ESCALATED') AND i.is_deleted=0
            <if test='processType != null'>AND i.process_type=#{processType}</if>
            <if test='status != null'>AND t.status=#{status}</if>
            <if test='keyword != null'>AND i.title LIKE CONCAT('%', #{keyword}, '%')</if>
            <if test='submittedFrom != null'>AND i.submitted_at&gt;=#{submittedFrom}</if>
            <if test='submittedBefore != null'>AND i.submitted_at&lt;#{submittedBefore}</if>
            </script>
            """)
    long countCompleted(@Param("userId") Long userId,
                        @Param("processType") String processType,
                        @Param("status") String status,
                        @Param("keyword") String keyword,
                        @Param("submittedFrom") LocalDateTime submittedFrom,
                        @Param("submittedBefore") LocalDateTime submittedBefore);

    @Select("""
            SELECT COUNT(*) AS total,
                   COALESCE(SUM(t.status='APPROVED'), 0) AS approved_count,
                   COALESCE(SUM(t.status='REJECTED'), 0) AS rejected_count,
                   COALESCE(SUM(t.status='CANCELLED'), 0) AS cancelled_count
            FROM process_task t
            JOIN process_instance i ON i.id=t.instance_id
            WHERE t.assignee_user_id=#{userId}
              AND t.status NOT IN ('PENDING','ESCALATED')
              AND t.handled_at>=#{startAt} AND t.handled_at<#{endAt}
              AND i.is_deleted=0
            """)
    ProcessStatisticsAggregateRow summarizeMyHandled(@Param("userId") Long userId,
                                                      @Param("startAt") LocalDateTime startAt,
                                                      @Param("endAt") LocalDateTime endAt);

    @Select("""
            SELECT i.process_type AS processType, COUNT(*) AS total
            FROM process_task t
            JOIN process_instance i ON i.id=t.instance_id
            WHERE (t.assignee_user_id=#{userId} OR (t.assignee_user_id IS NULL AND EXISTS (
                SELECT 1 FROM process_task_candidate c
                WHERE c.task_id=t.id AND c.candidate_user_id=#{userId}
            ))) AND t.status IN ('PENDING','ESCALATED') AND i.is_deleted=0
            GROUP BY i.process_type
            ORDER BY total DESC, i.process_type
            """)
    List<ProcessStatisticsCategoryRow> countMyPendingByProcessType(@Param("userId") Long userId);

    @Select("""
            SELECT DATE(t.handled_at) AS statisticDate,
                   COUNT(*) AS handledTasks,
                   COALESCE(SUM(t.status='APPROVED'), 0) AS approvedTasks,
                   COALESCE(SUM(t.status='REJECTED'), 0) AS rejectedTasks,
                   COALESCE(SUM(t.status='CANCELLED'), 0) AS cancelledTasks
            FROM process_task t
            JOIN process_instance i ON i.id=t.instance_id
            WHERE t.assignee_user_id=#{userId}
              AND t.status NOT IN ('PENDING','ESCALATED')
              AND t.handled_at>=#{startAt} AND t.handled_at<#{endAt}
              AND i.is_deleted=0
            GROUP BY DATE(t.handled_at)
            ORDER BY statisticDate
            """)
    List<ProcessStatisticsTrendRow> trendMyHandled(@Param("userId") Long userId,
                                                    @Param("startAt") LocalDateTime startAt,
                                                    @Param("endAt") LocalDateTime endAt);

    @Update("""
            UPDATE process_task t
            SET assignee_user_id=COALESCE(t.assignee_user_id, #{userId}),
                assignee_employee_id=COALESCE(t.assignee_employee_id, #{employeeId}),
                status=#{toStatus}, version=t.version+1, handled_at=NOW(),
                comment=#{comment}, update_time=NOW()
            WHERE t.id=#{id} AND t.status IN ('PENDING','ESCALATED') AND t.version=#{version}
              AND (t.assignee_user_id=#{userId} OR (t.assignee_user_id IS NULL AND EXISTS (
                  SELECT 1 FROM process_task_candidate c
                  WHERE c.task_id=t.id AND c.candidate_user_id=#{userId}
              )))
            """)
    int complete(@Param("id") Long id, @Param("toStatus") String toStatus,
                 @Param("comment") String comment, @Param("version") int version,
                 @Param("userId") Long userId, @Param("employeeId") Long employeeId);

    @Update("""
            UPDATE process_task t
            JOIN process_instance i ON i.id=t.instance_id
                                   AND i.status='RUNNING'
                                   AND i.is_deleted=0
            SET t.status='ESCALATED', t.version=t.version+1, t.update_time=#{escalatedAt}
            WHERE t.id=#{id}
              AND t.status='PENDING'
              AND t.version=#{version}
              AND t.due_time IS NOT NULL
              AND t.due_time<=#{escalatedAt}
            """)
    int escalateIfInstanceRunning(@Param("id") Long id, @Param("version") int version,
                                  @Param("escalatedAt") java.time.LocalDateTime escalatedAt);

    @Update("UPDATE process_task SET status='CANCELLED', version=version+1, handled_at=NOW(), comment=#{comment}, update_time=NOW() WHERE instance_id=#{instanceId} AND status IN ('PENDING','ESCALATED')")
    int cancelActive(@Param("instanceId") Long instanceId, @Param("comment") String comment);
}
