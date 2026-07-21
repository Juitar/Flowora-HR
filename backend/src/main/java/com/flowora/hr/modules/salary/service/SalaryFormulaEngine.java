package com.flowora.hr.modules.salary.service;

import java.math.BigDecimal;
import java.util.Map;

public interface SalaryFormulaEngine {
    void validate(String expression);

    BigDecimal evaluate(String expression, Map<String, BigDecimal> parameters);
}
