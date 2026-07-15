package com.flowora.hr.modules.process.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.process.entity.ProcessOutboxEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ProcessOutboxEventMapper extends BaseMapper<ProcessOutboxEvent> {
    @Select("""
            <script>
            SELECT id FROM process_outbox_event
            WHERE event_type IN
            <foreach collection='eventTypes' item='eventType' open='(' separator=',' close=')'>
              #{eventType}
            </foreach>
              AND (
                (status IN ('PENDING','FAILED')
                  AND (next_retry_time IS NULL OR next_retry_time &lt;= #{dueAt}))
                OR (status='PROCESSING' AND locked_until &lt;= #{dueAt})
              )
            ORDER BY COALESCE(next_retry_time, locked_until, create_time), id
            LIMIT #{limit}
            </script>
            """)
    List<Long> selectDeliverableIds(@Param("eventTypes") List<String> eventTypes,
                                    @Param("dueAt") LocalDateTime dueAt,
                                    @Param("limit") int limit);

    @Update("""
            UPDATE process_outbox_event
            SET status='PROCESSING', lock_token=#{lockToken}, locked_until=#{lockedUntil},
                next_retry_time=NULL, update_time=#{claimedAt}
            WHERE id=#{id}
              AND (
                (status IN ('PENDING','FAILED')
                  AND (next_retry_time IS NULL OR next_retry_time<=#{claimedAt}))
                OR (status='PROCESSING' AND locked_until<=#{claimedAt})
              )
            """)
    int claim(@Param("id") Long id,
              @Param("lockToken") String lockToken,
              @Param("claimedAt") LocalDateTime claimedAt,
              @Param("lockedUntil") LocalDateTime lockedUntil);

    @Update("""
            UPDATE process_outbox_event
            SET status='PUBLISHED', published_at=#{publishedAt}, error_message=NULL,
                lock_token=NULL, locked_until=NULL, update_time=#{publishedAt}
            WHERE id=#{id} AND status='PROCESSING' AND lock_token=#{lockToken}
            """)
    int acknowledge(@Param("id") Long id,
                    @Param("lockToken") String lockToken,
                    @Param("publishedAt") LocalDateTime publishedAt);

    @Update("""
            UPDATE process_outbox_event
            SET status=#{status}, retry_count=#{retryCount}, next_retry_time=#{nextRetryTime},
                error_message=#{errorMessage}, lock_token=NULL, locked_until=NULL,
                update_time=#{failedAt}
            WHERE id=#{id} AND status='PROCESSING' AND lock_token=#{lockToken}
            """)
    int recordFailure(@Param("id") Long id,
                      @Param("lockToken") String lockToken,
                      @Param("status") String status,
                      @Param("retryCount") int retryCount,
                      @Param("nextRetryTime") LocalDateTime nextRetryTime,
                      @Param("errorMessage") String errorMessage,
                      @Param("failedAt") LocalDateTime failedAt);

    @Select("""
            <script>
            SELECT * FROM process_outbox_event
            WHERE 1=1
            <if test='status != null'>AND status=#{status}</if>
            <if test='eventType != null'>AND event_type=#{eventType}</if>
            ORDER BY create_time DESC,id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<ProcessOutboxEvent> selectPage(@Param("status") String status,
                                        @Param("eventType") String eventType,
                                        @Param("offset") long offset,
                                        @Param("limit") long limit);

    @Select("""
            <script>
            SELECT COUNT(*) FROM process_outbox_event
            WHERE 1=1
            <if test='status != null'>AND status=#{status}</if>
            <if test='eventType != null'>AND event_type=#{eventType}</if>
            </script>
            """)
    long countPage(@Param("status") String status,
                   @Param("eventType") String eventType);

    @Update("""
            UPDATE process_outbox_event
            SET status='PENDING', retry_count=0, next_retry_time=#{retriedAt},
                published_at=NULL, error_message=NULL, lock_token=NULL, locked_until=NULL,
                manual_retry_count=manual_retry_count+1,
                last_manual_retry_by=#{operatorUserId}, last_manual_retry_at=#{retriedAt},
                update_time=#{retriedAt}
            WHERE id=#{id} AND status IN ('FAILED','DEAD')
            """)
    int manualRetry(@Param("id") Long id,
                    @Param("operatorUserId") Long operatorUserId,
                    @Param("retriedAt") LocalDateTime retriedAt);
}
