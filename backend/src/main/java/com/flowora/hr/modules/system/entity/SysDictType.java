package com.flowora.hr.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data @TableName("sys_dict_type")
public class SysDictType {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private String dictCode; private String dictName; private Boolean enabled; private String remark; private Integer isDeleted;
}
