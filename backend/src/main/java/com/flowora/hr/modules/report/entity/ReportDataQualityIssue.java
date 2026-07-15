package com.flowora.hr.modules.report.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("rpt_data_quality_issue")
public class ReportDataQualityIssue {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String summaryMonth;
    private String dataDomain;
    private String sourceType;
    private Long sourceId;
    private Long departmentId;
    private String ruleCode;
    private String severity;
    private String message;
    private String status;
    private String ignoreReason;
    private LocalDateTime detectedTime;
    private LocalDateTime resolvedTime;
    private Long resolverId;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer isDeleted;
    private Long creatorId;
    private Long updaterId;
}
