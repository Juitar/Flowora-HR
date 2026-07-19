package com.flowora.hr.modules.process.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.process.entity.ProcessCallbackEvent;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;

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

    @Test
    void rejectsLegacyRepairWhenUnpersistedBusinessFieldsWereChanged() {
        ProcessCallbackEvent changedReason = legacyEvent();
        changedReason.setPayloadJson(changedReason.getPayloadJson()
                .replace("\"reason\":null", "\"reason\":\"changed\""));
        assertThatThrownBy(() -> integrity.trustedLegacyHash(changedReason))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("完整载荷重建");

        ProcessCallbackEvent changedBusinessCode = legacyEvent();
        changedBusinessCode.setPayloadJson(changedBusinessCode.getPayloadJson()
                .replace("\"businessCode\":\"SAL-1\"", "\"businessCode\":\"SAL-2\""));
        assertThatThrownBy(() -> integrity.trustedLegacyHash(changedBusinessCode))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("完整载荷重建");
    }

    private ProcessCallbackEvent legacyEvent() {
        ProcessCallbackCompletedEvent payload = new ProcessCallbackCompletedEvent(
                "approval-1", 1, "approval-center", 100L,
                "SALARY_BATCH_APPROVAL", "SALARY", 200L, "SAL-1",
                "APPROVED", "salaryBatchCallback", null,
                LocalDateTime.of(2026, 7, 19, 12, 0));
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
        event.setPayloadHash(sha256(integrity.serialize(payload)));
        return event;
    }

    private String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
