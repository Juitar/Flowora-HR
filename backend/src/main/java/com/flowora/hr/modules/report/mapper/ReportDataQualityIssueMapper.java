package com.flowora.hr.modules.report.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.report.entity.ReportDataQualityIssue;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;

@Mapper
public interface ReportDataQualityIssueMapper extends BaseMapper<ReportDataQualityIssue> {
    @Insert("""
            INSERT INTO rpt_data_quality_issue
                (id, summary_month, data_domain, source_type, source_id, department_id,
                 rule_code, severity, message, status, detected_time,
                 is_deleted, creator_id, updater_id)
            VALUES
                (#{id}, #{summaryMonth}, #{dataDomain}, #{sourceType}, #{sourceId}, #{departmentId},
                 #{ruleCode}, #{severity}, #{message}, 'OPEN', #{detectedTime},
                 0, #{creatorId}, #{updaterId})
            ON DUPLICATE KEY UPDATE
                data_domain = VALUES(data_domain),
                department_id = VALUES(department_id),
                severity = VALUES(severity),
                message = VALUES(message),
                status = 'OPEN',
                ignore_reason = NULL,
                detected_time = VALUES(detected_time),
                resolved_time = NULL,
                resolver_id = NULL,
                update_time = CURRENT_TIMESTAMP,
                is_deleted = 0,
                updater_id = VALUES(updater_id)
            """)
    int upsertOpen(ReportDataQualityIssue issue);
}
