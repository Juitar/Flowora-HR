package com.flowora.hr.modules.salary.service;

import lombok.Builder;
import lombok.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class SalaryTaxCalculator {
    private static final List<TaxBracket> BRACKETS = List.of(
            new TaxBracket(new BigDecimal("36000"), new BigDecimal("0.03"), BigDecimal.ZERO),
            new TaxBracket(new BigDecimal("144000"), new BigDecimal("0.10"), new BigDecimal("2520")),
            new TaxBracket(new BigDecimal("300000"), new BigDecimal("0.20"), new BigDecimal("16920")),
            new TaxBracket(new BigDecimal("420000"), new BigDecimal("0.25"), new BigDecimal("31920")),
            new TaxBracket(new BigDecimal("660000"), new BigDecimal("0.30"), new BigDecimal("52920")),
            new TaxBracket(new BigDecimal("960000"), new BigDecimal("0.35"), new BigDecimal("85920")),
            new TaxBracket(null, new BigDecimal("0.45"), new BigDecimal("181920")));

    public TaxResult calculate(BigDecimal accumulatedIncome, BigDecimal accumulatedDeduction,
                               BigDecimal accumulatedSpecialDeduction, BigDecimal accumulatedPaidTax) {
        BigDecimal taxableIncome = accumulatedIncome.subtract(accumulatedDeduction)
                .subtract(accumulatedSpecialDeduction).max(BigDecimal.ZERO);
        TaxBracket bracket = BRACKETS.stream()
                .filter(item -> item.upperBound() == null || taxableIncome.compareTo(item.upperBound()) <= 0)
                .findFirst().orElseThrow();
        BigDecimal accumulatedTax = taxableIncome.multiply(bracket.rate()).subtract(bracket.quickDeduction())
                .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal rawCurrentTax = accumulatedTax.subtract(accumulatedPaidTax);
        BigDecimal currentTax = rawCurrentTax.max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        return TaxResult.builder().taxableIncome(taxableIncome.setScale(2, RoundingMode.HALF_UP))
                .rate(bracket.rate()).quickDeduction(bracket.quickDeduction())
                .accumulatedTax(accumulatedTax).currentTax(currentTax)
                .negativeTaxClamped(rawCurrentTax.signum() < 0).build();
    }

    private record TaxBracket(BigDecimal upperBound, BigDecimal rate, BigDecimal quickDeduction) {
    }

    @Value
    @Builder
    public static class TaxResult {
        BigDecimal taxableIncome;
        BigDecimal rate;
        BigDecimal quickDeduction;
        BigDecimal accumulatedTax;
        BigDecimal currentTax;
        boolean negativeTaxClamped;
    }
}
