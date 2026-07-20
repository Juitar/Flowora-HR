package com.flowora.hr.modules.permission.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.permission.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {
    @Select("""
            SELECT * FROM sys_role
            WHERE role_code = #{roleCode}
              AND built_in = 1
              AND status = 1
              AND is_deleted = 0
            LIMIT 1
            """)
    SysRole selectEnabledBuiltInByCode(@Param("roleCode") String roleCode);

    @Select("""
            SELECT DISTINCT r.*
            FROM sys_role r
            JOIN sys_user_role ur ON ur.role_id = r.id AND ur.is_deleted = 0
            WHERE ur.user_id = #{userId} AND r.status = 1 AND r.is_deleted = 0
            ORDER BY r.sort_order, r.id
            """)
    List<SysRole> selectEnabledByUserId(@Param("userId") Long userId);

    @Select("""
            SELECT ur.user_id
            FROM sys_user_role ur
            JOIN sys_role r ON r.id = ur.role_id
            WHERE r.role_code = #{roleCode}
              AND r.status = 1
              AND r.is_deleted = 0
              AND ur.is_deleted = 0
            ORDER BY ur.user_id
            """)
    List<Long> selectUserIdsByEnabledRoleCode(@Param("roleCode") String roleCode);

    @Select("""
            SELECT DISTINCT ur.user_id
            FROM sys_user_role ur
            JOIN sys_role r ON r.id = ur.role_id
            JOIN sys_role_permission rp ON rp.role_id = r.id AND rp.is_deleted = 0
            JOIN sys_permission p ON p.id = rp.permission_id
            WHERE p.permission_code = #{permissionCode}
              AND p.status = 1
              AND p.is_deleted = 0
              AND r.status = 1
              AND r.is_deleted = 0
              AND ur.is_deleted = 0
            ORDER BY ur.user_id
            """)
    List<Long> selectUserIdsByEnabledPermissionCode(@Param("permissionCode") String permissionCode);

    @Select("SELECT user_id FROM sys_user_role WHERE role_id=#{roleId} AND is_deleted=0 ORDER BY user_id")
    List<Long> selectUserIdsByRoleId(@Param("roleId") Long roleId);

    @Update("""
            UPDATE sys_role
            SET permission_version = permission_version + 1,
                updater_id = #{operatorId},
                update_time = NOW()
            WHERE id = #{roleId}
              AND permission_version = #{expectedVersion}
              AND is_deleted = 0
            """)
    int advancePermissionVersion(@Param("roleId") Long roleId,
                                 @Param("expectedVersion") int expectedVersion,
                                 @Param("operatorId") Long operatorId);

    @Select("""
            SELECT DISTINCT r.*
            FROM sys_role r
            JOIN sys_user_role ur ON ur.role_id = r.id AND ur.is_deleted = 0
            JOIN sys_role_permission rp ON rp.role_id = r.id AND rp.is_deleted = 0
            JOIN sys_permission p ON p.id = rp.permission_id AND p.is_deleted = 0
            WHERE ur.user_id = #{userId}
              AND p.permission_code = #{permissionCode}
              AND r.status = 1
              AND r.is_deleted = 0
            ORDER BY r.sort_order, r.id
            """)
    List<SysRole> selectEnabledByUserIdAndPermissionCode(
            @Param("userId") Long userId, @Param("permissionCode") String permissionCode);
}
