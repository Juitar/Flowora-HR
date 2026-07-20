package com.flowora.hr.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ChineseResidentIdCardValidator implements ConstraintValidator<ChineseResidentIdCard, String> {
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return ResidentIdentityCard.isValid(value);
    }
}
