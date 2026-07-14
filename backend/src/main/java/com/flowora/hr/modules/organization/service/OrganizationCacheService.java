package com.flowora.hr.modules.organization.service;

import java.time.Duration;
import java.util.Optional;

public interface OrganizationCacheService {
    <T> Optional<T> get(String key, Class<T> type);

    void put(String key, Object value, Duration ttl);
}
