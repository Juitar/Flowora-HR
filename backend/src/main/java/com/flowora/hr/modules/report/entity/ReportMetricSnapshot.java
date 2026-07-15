package com.flowora.hr.modules.report.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("rpt_metric_snapshot")
public class ReportMetricSnapshot {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String metricCode;
    private String metricName;
    private BigDecimal metricValue;
    private String dimensionType;
    private Long dimensionId;
    private LocalDate snapshotDate;
    private String qualityStatus;
    private LocalDateTime qualityCheckedTime;
    private LocalDateTime createTime;
}
