package com.flowora.hr.modules.auth.service;

import com.flowora.hr.modules.auth.dto.SecondFactorRequest;

public interface SecondFactorService {
    SecondFactorTicket issue(Long userId, SecondFactorRequest request);

    void consume(String ticket, Long userId, String purpose, Long businessId);

    record SecondFactorTicket(String ticket, long expiresIn) {
    }
}
