package com.flowora.hr.modules.salary.service;

public class SalaryTechnicalException extends RuntimeException {
    public SalaryTechnicalException(String message) {
        super(message);
    }

    public SalaryTechnicalException(String message, Throwable cause) {
        super(message, cause);
    }
}
