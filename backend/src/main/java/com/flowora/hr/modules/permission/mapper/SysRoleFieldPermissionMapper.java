package com.flowora.hr.modules.permission.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.permission.entity.SysRoleFieldPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysRoleFieldPermissionMapper extends BaseMapper<SysRoleFieldPermission> {
    @Select("""
            SELECT fp.*
            FROM sys_role_field_permission fp
            JOIN sys_user_role ur ON ur.role_id = fp.role_id AND ur.is_deleted = 0
            JOIN sys_role r ON r.id = ur.role_id AND r.status = 1 AND r.is_deleted = 0
            WHERE ur.user_id = #{userId}
              AND fp.module_code = #{resourceCode}
              AND fp.is_deleted = 0
            ORDER BY fp.field_code, fp.id
            """)
    List<SysRoleFieldPermission> selectEnabledByUserAndResource(
            @Param("userId") Long userId, @Param("resourceCode") String resourceCode);
}
