package com.flowora.hr.modules.process.mapper;

import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class ProcessMapperAnnotationTests {
    @Test
    void dynamicQueryScriptsCanBeParsedByMyBatis() {
        assertThatCode(() -> {
            Configuration configuration = new Configuration();
            configuration.addMapper(ProcessInstanceMapper.class);
            configuration.addMapper(ProcessTaskMapper.class);
            configuration.addMapper(ProcessTaskCandidateMapper.class);
            configuration.addMapper(ProcessHistoryMapper.class);
            configuration.addMapper(ProcessOutboxEventMapper.class);
        }).doesNotThrowAnyException();
    }

    @Test
    void listAndCountQueriesApplyTheSameSubmittedDateWindow() throws NoSuchMethodException {
        String instanceList = String.join("\n", ProcessInstanceMapper.class.getMethod("selectMy",
                Long.class, String.class, String.class, String.class, LocalDateTime.class,
                LocalDateTime.class, long.class, long.class).getAnnotation(Select.class).value());
        String instanceCount = String.join("\n", ProcessInstanceMapper.class.getMethod("countMy",
                Long.class, String.class, String.class, String.class, LocalDateTime.class,
                LocalDateTime.class).getAnnotation(Select.class).value());
        String taskList = String.join("\n", ProcessTaskMapper.class.getMethod("selectPending",
                Long.class, String.class, String.class, LocalDateTime.class, LocalDateTime.class,
                long.class, long.class).getAnnotation(Select.class).value());
        String taskCount = String.join("\n", ProcessTaskMapper.class.getMethod("countPending",
                Long.class, String.class, String.class, LocalDateTime.class,
                LocalDateTime.class).getAnnotation(Select.class).value());
        String completedList = String.join("\n", ProcessTaskMapper.class.getMethod("selectCompleted",
                Long.class, String.class, String.class, String.class, LocalDateTime.class,
                LocalDateTime.class, long.class, long.class).getAnnotation(Select.class).value());
        String completedCount = String.join("\n", ProcessTaskMapper.class.getMethod("countCompleted",
                Long.class, String.class, String.class, String.class, LocalDateTime.class,
                LocalDateTime.class).getAnnotation(Select.class).value());

        assertDateWindow(instanceList, "submitted_at");
        assertDateWindow(instanceCount, "submitted_at");
        assertDateWindow(taskList, "i.submitted_at");
        assertDateWindow(taskCount, "i.submitted_at");
        assertDateWindow(completedList, "i.submitted_at");
        assertDateWindow(completedCount, "i.submitted_at");
    }

    private void assertDateWindow(String sql, String column) {
        assertThat(sql).contains(column + "&gt;=#{submittedFrom}")
                .contains(column + "&lt;#{submittedBefore}");
    }

    @Test
    void timeoutPlainSqlAnnotationsUseNativeComparisonOperators() throws NoSuchMethodException {
        String selectSql = String.join("\n", ProcessTaskMapper.class
                .getMethod("selectDueTaskIds", LocalDateTime.class, int.class)
                .getAnnotation(Select.class).value());
        String updateSql = String.join("\n", ProcessTaskMapper.class
                .getMethod("escalateIfInstanceRunning", Long.class, int.class, LocalDateTime.class)
                .getAnnotation(Update.class).value());

        assertThat(selectSql).contains("due_time<=#{dueAt}").doesNotContain("&lt;");
        assertThat(updateSql).contains("due_time<=#{escalatedAt}").doesNotContain("&lt;");
    }

    @Test
    void outboxClaimPlainSqlAnnotationUsesNativeComparisonOperators() throws NoSuchMethodException {
        String updateSql = String.join("\n", ProcessOutboxEventMapper.class
                .getMethod("claim", Long.class, String.class, LocalDateTime.class, LocalDateTime.class)
                .getAnnotation(Update.class).value());

        assertThat(updateSql)
                .contains("next_retry_time<=#{claimedAt}")
                .contains("locked_until<=#{claimedAt}")
                .doesNotContain("&lt;");
    }
}
