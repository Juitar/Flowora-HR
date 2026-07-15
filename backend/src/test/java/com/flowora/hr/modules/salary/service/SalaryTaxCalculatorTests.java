package com.flowora.hr.modules.salary.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SalaryTaxCalculatorTests {
    private final SalaryTaxCalculator calculator = new SalaryTaxCalculator();

    @Test
    void appliesDocumentedCumulativeWithholdingBracket() {
        var result = calculator.calculate(new BigDecimal("200000"), new BigDecimal("30000"),
                new BigDecimal("10000"), new BigDecimal("10000"));
        assertEquals(new BigDecimal("160000.00"), result.getTaxableIncome());
        assertEquals(new BigDecimal("0.20"), result.getRate());
        assertEquals(new BigDecimal("5080.00"), result.getCurrentTax());
    }

    @Test
    void clampsNegativeTaxableIncomeAndCurrentTaxToZero() {
        var result = calculator.calculate(new BigDecimal("1000"), new BigDecimal("5000"),
                BigDecimal.ZERO, new BigDecimal("100"));
        assertEquals(new BigDecimal("0.00"), result.getTaxableIncome());
        assertEquals(new BigDecimal("0.00"), result.getCurrentTax());
    }
}
