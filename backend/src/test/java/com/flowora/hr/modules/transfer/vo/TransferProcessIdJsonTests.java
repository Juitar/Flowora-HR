package com.flowora.hr.modules.transfer.vo;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TransferProcessIdJsonTests {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void serializesSnowflakeProcessIdsAsStrings() throws Exception {
        long processId = 9_223_372_036_854_775L;
        var result = new TransferCreateResult(processId, "TRF-1", 0, "草稿", processId + 1, 0, false);

        String json = objectMapper.writeValueAsString(result);

        assertThat(json).contains("\"processId\":\"" + processId + "\"")
                .contains("\"processInstanceId\":\"" + (processId + 1) + "\"");
    }
}
