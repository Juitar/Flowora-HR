package com.flowora.hr.modules.organization.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.organization.entity.OrganizationEventOutbox;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OrganizationEventOutboxMapper extends BaseMapper<OrganizationEventOutbox> {
    @Select("""
            SELECT * FROM organization_event_outbox
            WHERE status IN ('PENDING', 'FAILED')
              AND (next_retry_time IS NULL OR next_retry_time <= NOW())
            ORDER BY create_time, id
            LIMIT 100
            """)
    List<OrganizationEventOutbox> selectDispatchable();
}
