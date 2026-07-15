package com.flowora.hr.modules.process.controller;

import com.flowora.hr.modules.process.vo.ProcessOutboxEventVO;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessOutboxControllerTests {
    @Test
    void protectsOperationsAndKeepsPayloadAndLeaseOutOfPublicResponse() {
        PreAuthorize authorization = ProcessOutboxController.class.getAnnotation(PreAuthorize.class);
        var responseFields = Arrays.stream(ProcessOutboxEventVO.class.getRecordComponents())
                .map(component -> component.getName())
                .toList();

        assertThat(authorization).isNotNull();
        assertThat(authorization.value()).isEqualTo("hasAuthority('process:outbox:manage')");
        assertThat(responseFields).doesNotContain("payloadJson", "lockToken", "lockedUntil");
    }
}
