package com.flowora.hr.modules.transfer.vo;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ResignationIntentResultJsonTests {
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Test
    void serializesSnowflakeIdsAsStringsAndKeepsIntentDetails() throws Exception {
        long intentId = 9_223_372_036_854_775L;
        long employeeId = intentId - 1;
        long processId = intentId - 2;
        var result = new ResignationIntentResult(intentId, "RIN-1", employeeId,
                LocalDate.of(2026, 7, 20), "PERSONAL_DEVELOPMENT", "职业规划调整",
                0, "待HR处理", processId, 0, false);

        String json = objectMapper.writeValueAsString(result);

        assertThat(json).contains("\"intentId\":\"" + intentId + "\"")
                .contains("\"employeeId\":\"" + employeeId + "\"")
                .contains("\"relatedProcessId\":\"" + processId + "\"")
                .contains("\"reasonType\":\"PERSONAL_DEVELOPMENT\"")
                .contains("\"reasonDetail\":\"职业规划调整\"");
    }
}
