package com.flowora.hr.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data @TableName("sys_config")
public class SysConfig {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private String configKey; private String configValue; private String configName; private String configGroup;
    private String valueType; private Boolean editable; private String remark; private Long creatorId; private Long updaterId; private Integer isDeleted;
}
