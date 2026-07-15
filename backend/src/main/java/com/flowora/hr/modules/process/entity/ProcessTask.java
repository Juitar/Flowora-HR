package com.flowora.hr.modules.process.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("process_task")
public class ProcessTask {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long instanceId;
    private String nodeKey;
    private String nodeName;
    private Long assigneeUserId;
    private Long assigneeEmployeeId;
    private String status;
    private Integer version;
    private LocalDateTime dueTime;
    private LocalDateTime handledAt;
    private String comment;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
