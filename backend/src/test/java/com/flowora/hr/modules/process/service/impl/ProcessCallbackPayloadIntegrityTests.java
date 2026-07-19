package com.flowora.hr.modules.process.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.process.entity.ProcessCallbackEvent;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProcessCallbackPayloadIntegrityTests {
    private final ProcessCallbackPayloadIntegrity integrity =
            new ProcessCallbackPayloadIntegrity(new ObjectMapper().findAndRegisterModules());

    @Test
    void hashesEquivalentJsonRepresentationsIdentically() {
        String original = "{\"result\":\"APPROVED\",\"nested\":{\"z\":2,\"a\":1},\"items\":[2,1]}";
        String mysqlRepresentation = "{\"items\": [2, 1], \"nested\": {\"a\": 1, \"z\": 2}, \"result\": \"APPROVED\"}";

        assertThat(integrity.hash(original)).isEqualTo(integrity.hash(mysqlRepresentation));
        assertThat(integrity.hash("{\"items\":[1,2]}"))
                .isNotEqualTo(integrity.hash("{\"items\":[2,1]}"));
    }

    @Test
    void trustsLegacyPayloadOnlyWhenImmutableIdentityMatches() {
        ProcessCallbackEvent event = legacyEvent();

        assertThat(integrity.trustedLegacyHash(event)).isEqualTo(integrity.hash(event.getPayloadJson()));

        event.setBusinessId(999L);
        assertThatThrownBy(() -> integrity.trustedLegacyHash(event))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("不可变事件标识");
    }

    private ProcessCallbackEvent legacyEvent() {
        ProcessCallbackEvent event = new ProcessCallbackEvent();
        event.setEventId("approval-1");
        event.setInstanceId(100L);
        event.setBusinessModule("SALARY");
        event.setBusinessId(200L);
        event.setResult("APPROVED");
        event.setCallbackKey("salaryBatchCallback");
        event.setPayloadJson("""
                {"result":"APPROVED","eventId":"approval-1","schemaVersion":1,
                 "producer":"approval-center","processInstanceId":100,
                 "processType":"SALARY_BATCH_APPROVAL","businessModule":"SALARY",
                 "businessId":200,"businessCode":"SAL-1",
                 "callbackKey":"salaryBatchCallback","reason":null,
                 "occurredAt":"2026-07-19T12:00:00"}
                """);
        return event;
    }
}
