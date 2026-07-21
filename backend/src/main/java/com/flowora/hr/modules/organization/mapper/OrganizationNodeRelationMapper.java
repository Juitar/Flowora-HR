package com.flowora.hr.modules.organization.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.organization.entity.OrganizationNodeRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface OrganizationNodeRelationMapper extends BaseMapper<OrganizationNodeRelation> {
    @Select("""
            SELECT * FROM organization_node_relation
            WHERE child_node_id = #{childNodeId} AND relation_type = 'PRIMARY' AND current_flag = 1
            FOR UPDATE
            """)
    OrganizationNodeRelation selectCurrentForUpdate(@Param("childNodeId") Long childNodeId);

    @Select("""
            SELECT * FROM organization_node_relation
            WHERE parent_node_id = #{parentNodeId} AND relation_type = 'PRIMARY' AND current_flag = 1
            ORDER BY sort_order, id
            FOR UPDATE
            """)
    List<OrganizationNodeRelation> selectCurrentChildrenForUpdate(@Param("parentNodeId") Long parentNodeId);

    @Select("""
            SELECT * FROM organization_node_relation
            WHERE current_flag = 1 AND relation_type = 'PRIMARY' AND node_path LIKE CONCAT(#{path}, '%')
            ORDER BY node_level, sort_order, id
            """)
    List<OrganizationNodeRelation> selectCurrentSubtree(@Param("path") String path);

    @Select("""
            SELECT * FROM organization_node_relation
            WHERE relation_type = 'PRIMARY'
              AND effective_start_time <= #{effectiveTime}
              AND (effective_end_time IS NULL OR effective_end_time > #{effectiveTime})
            ORDER BY node_level, sort_order, id
            """)
    List<OrganizationNodeRelation> selectEffectiveAt(@Param("effectiveTime") LocalDateTime effectiveTime);
}
