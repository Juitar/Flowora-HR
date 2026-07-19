package com.flowora.hr.modules.process.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("process_task_candidate")
public class ProcessTaskCandidate {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long taskId;
    private Long candidateUserId;
    private Long candidateEmployeeId;
    private String roleCode;
    private String scopeType;
    private Integer scopeDataVersion;
    private LocalDateTime createTime;
}
