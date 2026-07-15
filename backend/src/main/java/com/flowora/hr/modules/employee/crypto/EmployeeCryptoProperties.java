package com.flowora.hr.modules.employee.crypto;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "employee.crypto")
public record EmployeeCryptoProperties(@NotBlank String secretKey) {
}
