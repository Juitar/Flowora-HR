package com.flowora.hr.modules.salary.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.service.impl.SalaryFormulaEngineImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SalaryFormulaEngineTests {
    private final SalaryFormulaEngine engine = new SalaryFormulaEngineImpl();

    @Test
    void evaluatesWhitelistedArithmeticWithMoneyRounding() {
        BigDecimal result = engine.evaluate(
                "BASE_SALARY / 21.75 / 8 * PAYABLE_OVERTIME_HOURS * 1.5",
                Map.of("BASE_SALARY", new BigDecimal("8700"), "PAYABLE_OVERTIME_HOURS", new BigDecimal("8")));
        assertEquals(new BigDecimal("600.00"), result);
    }

    @Test
    void rejectsUnknownOrMissingParametersAndDivisionByZero() {
        assertThrows(BusinessException.class, () -> engine.evaluate("RUNTIME_EXEC + 1", Map.of()));
        assertThrows(BusinessException.class, () -> engine.evaluate("BASE_SALARY + 1", Map.of()));
        assertThrows(BusinessException.class, () -> engine.evaluate("BASE_SALARY / 0",
                Map.of("BASE_SALARY", BigDecimal.ONE)));
    }

    @Test
    void validatesSyntaxWithoutRequiringRuntimeParametersOrRejectingDataDependentZero() {
        engine.validate("BASE_SALARY / (WORK_DAYS - ACTUAL_WORK_DAYS)");
        assertThrows(BusinessException.class, () -> engine.validate("UNKNOWN_VALUE + 1"));
        assertThrows(BusinessException.class, () -> engine.validate("BASE_SALARY +"));
    }
}
