package com.flowora.hr.modules.auth.service;

import java.util.Optional;

public interface UserIdentityQueryService {
    Optional<UserIdentity> findByUserId(Long userId);

    Optional<UserIdentity> findActiveByUserId(Long userId);

    Optional<UserIdentity> findActiveByEmployeeId(Long employeeId);

    record UserIdentity(Long userId, Long employeeId, String displayName) {
    }
}
