package com.flowora.hr.modules.process.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.process.entity.ProcessCallbackEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ProcessCallbackEventMapper extends BaseMapper<ProcessCallbackEvent> {
    @Select("""
            SELECT id FROM process_callback_event
            WHERE delivery_status IN ('PENDING','RETRYING')
              AND (next_retry_time IS NULL OR next_retry_time <= #{dueAt})
            ORDER BY COALESCE(next_retry_time, create_time), id
            LIMIT #{limit}
            """)
    List<Long> selectDeliverableIds(@Param("dueAt") LocalDateTime dueAt,
                                    @Param("limit") int limit);

    @Update("""
            UPDATE process_callback_event
            SET delivery_status='RETRYING', next_retry_time=#{leaseUntil},
                consumer_name=NULL, consumer_status=NULL, ack_request_id=NULL,
                acknowledged_at=NULL, update_time=#{claimedAt}
            WHERE id=#{id}
              AND delivery_status IN ('PENDING','RETRYING')
              AND (next_retry_time IS NULL OR next_retry_time <= #{claimedAt})
            """)
    int claim(@Param("id") Long id,
              @Param("claimedAt") LocalDateTime claimedAt,
              @Param("leaseUntil") LocalDateTime leaseUntil);

    @Update("""
            UPDATE process_callback_event
            SET delivery_status=#{status}, retry_count=#{retryCount},
                next_retry_time=#{nextRetryTime},
                last_error_code=CASE WHEN consumer_status='RETRYABLE_FAILED'
                    THEN last_error_code ELSE #{errorCode} END,
                last_error=CASE WHEN consumer_status='RETRYABLE_FAILED'
                    THEN last_error ELSE #{errorSummary} END,
                update_time=#{failedAt}
            WHERE id=#{id} AND delivery_status='RETRYING'
              AND (consumer_status IS NULL OR consumer_status='RETRYABLE_FAILED')
            """)
    int recordDeliveryFailure(@Param("id") Long id,
                              @Param("status") String status,
                              @Param("retryCount") int retryCount,
                              @Param("nextRetryTime") LocalDateTime nextRetryTime,
                              @Param("errorCode") String errorCode,
                              @Param("errorSummary") String errorSummary,
                              @Param("failedAt") LocalDateTime failedAt);

    @Update("""
            UPDATE process_callback_event
            SET delivery_status='PENDING', retry_count=0, next_retry_time=NULL,
                last_error_code=NULL, last_error=NULL,
                consumer_name=NULL, consumer_status=NULL, ack_request_id=NULL,
                acknowledged_at=NULL, update_time=#{retriedAt}
            WHERE id=#{id}
              AND (delivery_status='DEAD' OR consumer_status='FAILED')
            """)
    int resetForManualRetry(@Param("id") Long id,
                            @Param("retriedAt") LocalDateTime retriedAt);

    @Update("""
            UPDATE process_callback_event
            SET payload_hash=#{newHash}, update_time=#{repairedAt}
            WHERE id=#{id} AND payload_hash=#{oldHash}
              AND (delivery_status='DEAD' OR consumer_status='FAILED')
            """)
    int repairPayloadHashForManualRetry(@Param("id") Long id,
                                        @Param("oldHash") String oldHash,
                                        @Param("newHash") String newHash,
                                        @Param("repairedAt") LocalDateTime repairedAt);
}
