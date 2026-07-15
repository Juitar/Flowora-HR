package com.flowora.hr.modules.process.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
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
            ORDER BY submitted_at DESC LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<ProcessInstance> selectMy(@Param("userId") Long userId,
                                   @Param("processType") String processType,
                                   @Param("status") String status,
                                   @Param("keyword") String keyword,
                                   @Param("offset") long offset, @Param("limit") long limit);

    @Select("""
            <script>
            SELECT COUNT(*) FROM process_instance
            WHERE applicant_user_id=#{userId} AND is_deleted=0
            <if test='processType != null'>AND process_type=#{processType}</if>
            <if test='status != null'>AND status=#{status}</if>
            <if test='keyword != null'>AND title LIKE CONCAT('%', #{keyword}, '%')</if>
            </script>
            """)
    long countMy(@Param("userId") Long userId,
                 @Param("processType") String processType,
                 @Param("status") String status,
                 @Param("keyword") String keyword);

    @Update("UPDATE process_instance SET version=version+1, update_time=NOW() WHERE id=#{id} AND status='RUNNING' AND version=#{version}")
    int advance(@Param("id") Long id, @Param("version") int version);

    @Update("UPDATE process_instance SET status=#{toStatus}, version=version+1, completed_at=NOW(), update_time=NOW() WHERE id=#{id} AND status=#{fromStatus} AND version=#{version}")
    int transition(@Param("id") Long id, @Param("fromStatus") String fromStatus,
                   @Param("toStatus") String toStatus, @Param("version") int version);
}
