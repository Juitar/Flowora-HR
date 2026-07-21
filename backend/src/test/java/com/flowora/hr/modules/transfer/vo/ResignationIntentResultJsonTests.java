package com.flowora.hr.modules.transfer.vo;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ResignationIntentResultJsonTests {
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Test
    void serializesSnowflakeIdsAndEmployeeIdentity() throws Exception {
        long intentId = 9_223_372_036_854_775L;
        long employeeId = intentId - 1;
        long processId = intentId - 2;
        var result = new ResignationIntentResult(intentId, "RIN-1", employeeId,
                "Zhang San", "E2026001", LocalDate.of(2026, 7, 20),
                "PERSONAL_DEVELOPMENT", "career change", 0, "pending", processId, 0, false);

        String json = objectMapper.writeValueAsString(result);

        assertThat(json).contains("\"intentId\":\"" + intentId + "\"")
                .contains("\"employeeId\":\"" + employeeId + "\"")
                .contains("\"relatedProcessId\":\"" + processId + "\"")
                .contains("\"employeeName\":\"Zhang San\"")
                .contains("\"employeeNo\":\"E2026001\"")
                .contains("\"reasonType\":\"PERSONAL_DEVELOPMENT\"")
                .contains("\"reasonDetail\":\"career change\"");
    }
}
