package com.flowora.hr.modules.report.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("rpt_export_task")
public class ReportExportTask {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String reportType;
    private Long requesterId;
    private String requestId;
    private String queryParams;
    private String status;
    private Long fileId;
    private String errorMessage;
    private String errorCode;
    private LocalDateTime startTime;
    private LocalDateTime finishTime;
    private LocalDateTime expireTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer isDeleted;
    private Long creatorId;
    private Long updaterId;
}
