package com.flowora.hr.modules.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.auth.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
    @Select("SELECT * FROM sys_user WHERE employee_id = #{employeeId} LIMIT 1 FOR UPDATE")
    SysUser selectByEmployeeIdForUpdate(@Param("employeeId") Long employeeId);

    @Select("SELECT * FROM sys_user WHERE employee_no = #{employeeNo} LIMIT 1 FOR UPDATE")
    SysUser selectByEmployeeNoForUpdate(@Param("employeeNo") String employeeNo);

    @Select("""
            <script>
            SELECT * FROM sys_user WHERE is_deleted=0
            <if test='status != null'>AND status=#{status}</if>
            <if test='keyword != null'>
                AND (employee_no LIKE CONCAT('%', #{keyword}, '%')
                     OR real_name LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            ORDER BY create_time DESC, id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<SysUser> selectAccountPage(@Param("status") String status,
                                    @Param("keyword") String keyword,
                                    @Param("offset") long offset,
                                    @Param("limit") long limit);

    @Select("""
            <script>
            SELECT COUNT(*) FROM sys_user WHERE is_deleted=0
            <if test='status != null'>AND status=#{status}</if>
            <if test='keyword != null'>
                AND (employee_no LIKE CONCAT('%', #{keyword}, '%')
                     OR real_name LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            </script>
            """)
    long countAccounts(@Param("status") String status, @Param("keyword") String keyword);

    @Update("""
            UPDATE sys_user
            SET failed_login_count = failed_login_count + 1,
                status = CASE WHEN failed_login_count + 1 >= #{maxFailures} THEN 'LOCKED' ELSE status END,
                locked_until = CASE WHEN failed_login_count + 1 >= #{maxFailures} THEN #{lockedUntil} ELSE locked_until END,
                update_time = NOW()
            WHERE id = #{userId} AND is_deleted = 0
            """)
    int recordLoginFailure(@Param("userId") Long userId,
                           @Param("maxFailures") int maxFailures,
                           @Param("lockedUntil") LocalDateTime lockedUntil);

    @Update("""
            UPDATE sys_user u
            JOIN sys_user_role ur ON ur.user_id = u.id AND ur.is_deleted = 0
            SET u.token_version = u.token_version + 1,
                u.update_time = NOW()
            WHERE ur.role_id = #{roleId} AND u.is_deleted = 0
            """)
    int incrementTokenVersionsByRoleId(@Param("roleId") Long roleId);

    @Update("""
            UPDATE sys_user
            SET token_version = token_version + 1,
                update_time = NOW()
            WHERE id = #{userId} AND is_deleted = 0
            """)
    int incrementTokenVersion(@Param("userId") Long userId);
}
