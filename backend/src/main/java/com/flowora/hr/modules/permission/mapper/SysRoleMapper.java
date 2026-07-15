package com.flowora.hr.modules.permission.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.permission.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {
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
}
