package com.flowora.hr.modules.auth.service;

import com.flowora.hr.modules.auth.dto.AccountAuthorization;

import java.util.Collection;
import java.util.Optional;

public interface AccountAuthorizationService {
    Optional<AccountAuthorization> findByUserId(Long userId);

    void invalidateUserSession(Long userId);

    void invalidateUserSessions(Collection<Long> userIds);
}
