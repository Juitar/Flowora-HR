package com.flowora.hr.modules.organization.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.organization.entity.OrganizationRevision;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrganizationRevisionMapper extends BaseMapper<OrganizationRevision> {
    @Select("SELECT * FROM organization_revision WHERE id = 1 FOR UPDATE")
    OrganizationRevision selectSingletonForUpdate();
}
