package com.flowora.hr.modules.permission.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("sys_role_field_permission")
public class SysRoleFieldPermission {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long roleId;
    private String moduleCode;
    private String fieldCode;
    private String fieldName;
    private String permissionAction;
    private String maskType;
    @TableLogic
    private Boolean isDeleted;
}
