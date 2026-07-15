package com.flowora.hr.modules.permission.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.permission.entity.SysPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysPermissionMapper extends BaseMapper<SysPermission> {
    @Select("""
            SELECT DISTINCT p.*
            FROM sys_permission p
            JOIN sys_role_permission rp ON rp.permission_id = p.id AND rp.is_deleted = 0
            JOIN sys_user_role ur ON ur.role_id = rp.role_id AND ur.is_deleted = 0
            JOIN sys_role r ON r.id = ur.role_id AND r.status = 1 AND r.is_deleted = 0
            WHERE ur.user_id = #{userId} AND p.status = 1 AND p.is_deleted = 0
            ORDER BY p.sort_order, p.id
            """)
    List<SysPermission> selectEnabledByUserId(@Param("userId") Long userId);
}
