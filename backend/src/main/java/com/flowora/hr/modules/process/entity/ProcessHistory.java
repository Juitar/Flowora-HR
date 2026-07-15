package com.flowora.hr.modules.process.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("process_history")
public class ProcessHistory {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long instanceId;
    private Long taskId;
    private String action;
    private Long operatorUserId;
    private Long operatorEmployeeId;
    private String operatorName;
    private String comment;
    private String requestId;
    private String fromStatus;
    private String toStatus;
    private LocalDateTime createTime;
}
