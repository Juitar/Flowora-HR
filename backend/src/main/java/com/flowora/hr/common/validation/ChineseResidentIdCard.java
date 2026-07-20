package com.flowora.hr.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = ChineseResidentIdCardValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ChineseResidentIdCard {
    String message() default "身份证号必须为有效的18位居民身份证号";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
