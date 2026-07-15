package com.flowora.hr.modules.transfer.integration;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public interface TransferActorProvider {
    Long userId();
    Long employeeId();

    default boolean hasAuthority(String permission) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .anyMatch(a -> permission.equals(a.getAuthority()));
    }
}
