package com.flowora.hr.modules.auth.security;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthSecurityConfigurationTests {
    private final CurrentUserProvider users = new AuthSecurityConfiguration().currentUserProvider();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void mapsAuthenticatedJwtPrincipalToCurrentUser() {
        AuthPrincipal principal = new AuthPrincipal(10L, 20L, "E0001", "测试用户", 1,
                List.of("EMPLOYEE"), Set.of("profile:me:view", "file:upload"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));

        CurrentUser current = users.currentUser();

        assertThat(current.userId()).isEqualTo(10L);
        assertThat(current.employeeId()).isEqualTo(20L);
        assertThat(current.username()).isEqualTo("E0001");
        assertThat(current.authorities()).containsExactlyInAnyOrder("profile:me:view", "file:upload");
    }

    @Test
    void rejectsMissingAuthentication() {
        assertThatThrownBy(users::currentUser)
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void rejectsAuthenticationWithoutJwtPrincipal() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("developer", null, List.of()));

        assertThatThrownBy(users::currentUser)
                .isInstanceOf(BusinessException.class);
    }
}
