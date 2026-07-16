package com.flowora.hr.modules.salary.support;

import com.flowora.hr.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SalaryAccountScopeCodecTests {
    @Test
    void preservesSnowflakeIdentifiersAsStrings() {
        assertEquals(List.of("9007199254740993", "7"),
                SalaryAccountScopeCodec.decode("[9007199254740993,\"7\"]"));
    }

    @Test
    void rejectsLegacyOrMalformedScopeJson() {
        assertThrows(BusinessException.class, () -> SalaryAccountScopeCodec.decode("[\"not-an-id\"]"));
        assertThrows(BusinessException.class, () -> SalaryAccountScopeCodec.decode("{}"));
    }

    @Test
    void malformedHistoricalScopeDoesNotBreakAccountList() {
        assertEquals(List.of(), SalaryAccountScopeCodec.decodeOrEmpty("{}"));
        assertEquals(List.of(), SalaryAccountScopeCodec.decodeOrEmpty(null));
    }
}
