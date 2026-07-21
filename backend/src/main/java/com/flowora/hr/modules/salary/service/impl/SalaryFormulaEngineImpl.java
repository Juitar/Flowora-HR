package com.flowora.hr.modules.salary.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.service.SalaryFormulaEngine;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Set;

@Component
public class SalaryFormulaEngineImpl implements SalaryFormulaEngine {
    private static final MathContext CONTEXT = MathContext.DECIMAL128;
    private static final Set<String> ALLOWED_PARAMETERS = Set.of(
            "BASE_SALARY", "POSITION_ALLOWANCE", "PROBATION_RATIO", "PERFORMANCE_BONUS",
            "WORK_DAYS", "ACTUAL_WORK_DAYS", "LATE_COUNT", "LATE_MINUTES",
            "EARLY_LEAVE_COUNT", "EARLY_LEAVE_MINUTES", "ABSENCE_DAYS", "LEAVE_DAYS",
            "PAID_LEAVE_DAYS", "UNPAID_LEAVE_DAYS", "OVERTIME_HOURS", "COMP_TIME_HOURS",
            "PAYABLE_OVERTIME_HOURS", "SOCIAL_SECURITY",
            "HOUSING_FUND", "SPECIAL_ADDITIONAL_DEDUCTION");

    @Override
    public void validate(String expression) {
        parse(expression, Map.of(), true);
    }

    @Override
    public BigDecimal evaluate(String expression, Map<String, BigDecimal> parameters) {
        return parse(expression, parameters, false).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal parse(String expression, Map<String, BigDecimal> parameters, boolean validationOnly) {
        if (expression == null || expression.isBlank()) {
            throw invalid("薪资公式不能为空");
        }
        try {
            Parser parser = new Parser(expression, parameters == null ? Map.of() : parameters, validationOnly);
            BigDecimal result = parser.parseExpression();
            parser.skipWhitespace();
            if (!parser.isEnd()) throw invalid("薪资公式包含非法字符");
            return result;
        } catch (BusinessException exception) {
            throw exception;
        } catch (ArithmeticException exception) {
            throw invalid("薪资公式计算失败");
        }
    }

    private static BusinessException invalid(String message) {
        return new BusinessException(2_08_002, message);
    }

    private static final class Parser {
        private final String expression;
        private final Map<String, BigDecimal> parameters;
        private final boolean validationOnly;
        private int position;

        private Parser(String expression, Map<String, BigDecimal> parameters, boolean validationOnly) {
            this.expression = expression;
            this.parameters = parameters;
            this.validationOnly = validationOnly;
        }

        private BigDecimal parseExpression() {
            BigDecimal value = parseTerm();
            while (true) {
                skipWhitespace();
                if (consume('+')) value = value.add(parseTerm(), CONTEXT);
                else if (consume('-')) value = value.subtract(parseTerm(), CONTEXT);
                else return value;
            }
        }

        private BigDecimal parseTerm() {
            BigDecimal value = parseFactor();
            while (true) {
                skipWhitespace();
                if (consume('*')) value = value.multiply(parseFactor(), CONTEXT);
                else if (consume('/')) {
                    BigDecimal divisor = parseFactor();
                    if (divisor.signum() == 0 && !validationOnly) throw invalid("薪资公式不能除以零");
                    if (divisor.signum() == 0) divisor = BigDecimal.ONE;
                    value = value.divide(divisor, CONTEXT);
                } else return value;
            }
        }

        private BigDecimal parseFactor() {
            skipWhitespace();
            if (consume('+')) return parseFactor();
            if (consume('-')) return parseFactor().negate(CONTEXT);
            if (consume('(')) {
                BigDecimal value = parseExpression();
                skipWhitespace();
                if (!consume(')')) throw invalid("薪资公式括号不匹配");
                return value;
            }
            if (isEnd()) throw invalid("薪资公式不完整");
            char current = expression.charAt(position);
            if (Character.isDigit(current) || current == '.') return parseNumber();
            if (Character.isLetter(current) || current == '_') return parseVariable();
            throw invalid("薪资公式包含非法字符");
        }

        private BigDecimal parseNumber() {
            int start = position;
            while (!isEnd() && (Character.isDigit(expression.charAt(position)) || expression.charAt(position) == '.')) position++;
            try {
                return new BigDecimal(expression.substring(start, position), CONTEXT);
            } catch (NumberFormatException exception) {
                throw invalid("薪资公式数字格式不合法");
            }
        }

        private BigDecimal parseVariable() {
            int start = position;
            while (!isEnd() && (Character.isLetterOrDigit(expression.charAt(position)) || expression.charAt(position) == '_')) position++;
            String name = expression.substring(start, position);
            if (!ALLOWED_PARAMETERS.contains(name)) throw invalid("薪资公式引用了未开放参数");
            if (validationOnly) return BigDecimal.ONE;
            BigDecimal value = parameters.get(name);
            if (value == null) throw new BusinessException(2_08_003, "薪资公式参数缺失: " + name);
            return value;
        }

        private boolean consume(char expected) {
            if (!isEnd() && expression.charAt(position) == expected) {
                position++;
                return true;
            }
            return false;
        }

        private void skipWhitespace() {
            while (!isEnd() && Character.isWhitespace(expression.charAt(position))) position++;
        }

        private boolean isEnd() {
            return position >= expression.length();
        }
    }
}
