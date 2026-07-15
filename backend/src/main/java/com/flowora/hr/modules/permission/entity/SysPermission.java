package com.flowora.hr.modules.permission.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("sys_permission")
public class SysPermission {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long parentId;
    private String permissionCode;
    private String permissionName;
    private String permissionType;
    private String moduleCode;
    private String routePath;
    private String apiUrl;
    private String httpMethod;
    private String component;
    private String icon;
    private Integer sortOrder;
    private Boolean status;
    private Boolean hidden;
    @TableLogic
    private Boolean isDeleted;
}
