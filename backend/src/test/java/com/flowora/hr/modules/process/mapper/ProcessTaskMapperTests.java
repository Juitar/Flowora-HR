package com.flowora.hr.modules.process.mapper;

import org.apache.ibatis.annotations.Update;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessTaskMapperTests {
    @Test
    void completionAtomicallyClaimsOnlyAnEligibleCandidate() throws Exception {
        Update update = ProcessTaskMapper.class.getMethod("complete", Long.class, String.class,
                        String.class, int.class, Long.class, Long.class)
                .getAnnotation(Update.class);
        String sql = String.join(" ", update.value()).replaceAll("\\s+", " ");

        assertThat(sql).contains("assignee_user_id=COALESCE(t.assignee_user_id, #{userId})")
                .contains("t.version=#{version}")
                .contains("t.assignee_user_id=#{userId}")
                .contains("FROM process_task_candidate c")
                .contains("c.candidate_user_id=#{userId}");
    }

    @Test
    void atomicEscalationRequiresTheRelatedInstanceToRemainRunning() throws Exception {
        Update update = ProcessTaskMapper.class
                .getMethod("escalateIfInstanceRunning", Long.class, int.class, LocalDateTime.class)
                .getAnnotation(Update.class);
        String sql = String.join(" ", update.value()).replaceAll("\\s+", " ");

        assertThat(sql).contains("JOIN process_instance i ON i.id=t.instance_id")
                .contains("i.status='RUNNING'")
                .contains("i.is_deleted=0")
                .contains("t.status='PENDING'")
                .contains("t.version=#{version}")
                .contains("t.due_time<=#{escalatedAt}");
    }
}
