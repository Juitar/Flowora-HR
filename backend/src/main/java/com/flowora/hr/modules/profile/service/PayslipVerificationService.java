package com.flowora.hr.modules.profile.service;

/**
 * Sensitive-operation verification contract supplied by the authentication module.
 * A successful verification is scoped to one user and one payslip and is expected
 * to expire after the authentication module's configured verification window.
 */
public interface PayslipVerificationService {
    boolean isVerified(Long userId, Long payslipId);
}
