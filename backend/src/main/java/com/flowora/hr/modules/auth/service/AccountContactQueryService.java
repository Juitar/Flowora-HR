package com.flowora.hr.modules.auth.service;

import com.flowora.hr.modules.auth.dto.AccountContact;

import java.util.Optional;

public interface AccountContactQueryService {
    Optional<AccountContact> findByUserId(Long userId);

    Optional<AccountContact> findByEmployeeId(Long employeeId);
}
