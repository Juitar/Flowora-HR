package com.flowora.hr.modules.profile.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.Data;
@Data @TableName("sys_user_preference") public class SysUserPreference { @TableId(type=IdType.ASSIGN_ID) private Long id; private Long userId; private String dashboardLayout; private String notifyPreferences; private String theme; @Version private Integer version; private Integer isDeleted; }
