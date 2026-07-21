package com.flowora.hr.common.security;

import java.util.Set;

public record CurrentUser(Long userId, Long employeeId, String username, Set<String> authorities) {
    public boolean hasAuthority(String authority) {
        return authorities.contains(authority) || authorities.contains("*");
    }
}
