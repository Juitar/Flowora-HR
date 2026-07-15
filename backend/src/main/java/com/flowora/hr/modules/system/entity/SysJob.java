package com.flowora.hr.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data @TableName("sys_job")
public class SysJob {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private String jobCode; private String jobName; private String cronExpression; private String beanName; private Boolean enabled; private String remark; private Integer isDeleted;
}
