package com.flowora.hr.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data @TableName("sys_job_log")
public class SysJobLog {
    @TableId(type = IdType.ASSIGN_ID) private Long id;
    private Long jobId; private String jobCode; private LocalDateTime startTime; private LocalDateTime endTime; private Integer durationMs;
    private String executeStatus; private String errorMessage; private String triggerType;
}
