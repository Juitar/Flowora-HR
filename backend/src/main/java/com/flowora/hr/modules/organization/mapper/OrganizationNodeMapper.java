package com.flowora.hr.modules.organization.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.organization.entity.OrganizationNode;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;

@Mapper
public interface OrganizationNodeMapper extends BaseMapper<OrganizationNode> {
    @Select("""
            <script>
            SELECT * FROM organization_node WHERE id IN
            <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>
            </script>
            """)
    List<OrganizationNode> selectIncludingDeletedByIds(@Param("ids") Collection<Long> ids);
}
