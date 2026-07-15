package com.flowora.hr.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data @TableName("sys_dict_item")
public class SysDictItem {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long dictTypeId; private String itemLabel; private String itemValue; private Integer sortOrder; private Boolean enabled; private String remark; private Integer isDeleted;
}
