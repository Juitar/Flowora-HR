package com.flowora.hr.modules.organization.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("organization_node_relation")
public class OrganizationNodeRelation {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long parentNodeId;
    private Long childNodeId;
    private String relationType;
    private Integer sortOrder;
    private Integer nodeLevel;
    private Integer departmentLevel;
    private String nodePath;
    private LocalDateTime effectiveStartTime;
    private LocalDateTime effectiveEndTime;
    private Integer currentFlag;
    @TableField(exist = false)
    private Long currentChildKey;
    @Version
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Long creatorId;
    private Long updaterId;
}
