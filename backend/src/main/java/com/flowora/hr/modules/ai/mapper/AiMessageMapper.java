package com.flowora.hr.modules.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.ai.entity.AiMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface AiMessageMapper extends BaseMapper<AiMessage> {
    @Update("""
            UPDATE ai_message
               SET content_summary = #{content}, status = #{status}, last_sequence = #{lastSequence},
                   warnings = #{warnings}, error_code = #{errorCode}, update_time = CURRENT_TIMESTAMP
             WHERE id = #{id} AND is_deleted = 0 AND status IN ('PENDING', 'STREAMING')
            """)
    int finalizeMessage(@Param("id") Long id, @Param("content") String content,
                        @Param("status") String status, @Param("lastSequence") Integer lastSequence,
                        @Param("warnings") String warnings, @Param("errorCode") String errorCode);
}
