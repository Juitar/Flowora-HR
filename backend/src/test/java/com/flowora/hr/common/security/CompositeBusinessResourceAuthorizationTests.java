package com.flowora.hr.common.security;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CompositeBusinessResourceAuthorizationTests {
    private final CurrentUser user = new CurrentUser(1L, 2L, "E001", Set.of());

    @Test
    void delegatesKnownTypesAndFailsClosedForUnknownOrPolicyFailures() {
        BusinessResourceAccessPolicy allow = policy(Set.of("REPORT_EXPORT"), true, false);
        BusinessResourceAccessPolicy failure = policy(Set.of("EMPLOYEE_FLOW_EXPORT"), false, true);
        CompositeBusinessResourceAuthorization authorization =
                new CompositeBusinessResourceAuthorization(List.of(allow, failure));

        assertThat(authorization.canAccess(user, "REPORT_EXPORT", 1L, "download")).isTrue();
        assertThat(authorization.canAccess(user, "UNKNOWN", 1L, "download")).isFalse();
        assertThat(authorization.canAccess(user, "EMPLOYEE_FLOW_EXPORT", 1L, "download")).isFalse();
        assertThat(authorization.canAccess(user, null, 1L, "download")).isFalse();
    }

    @Test
    void rejectsDuplicateBusinessTypeOwnersAtStartup() {
        assertThatThrownBy(() -> new CompositeBusinessResourceAuthorization(List.of(
                policy(Set.of("REPORT_EXPORT"), true, false),
                policy(Set.of("REPORT_EXPORT"), false, false))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("REPORT_EXPORT");
    }

    private BusinessResourceAccessPolicy policy(Set<String> types, boolean result, boolean failure) {
        return new BusinessResourceAccessPolicy() {
            @Override public Set<String> businessTypes() { return types; }
            @Override public boolean canAccess(CurrentUser currentUser, String businessType,
                                               Long businessId, String action) {
                if (failure) throw new IllegalStateException("dependency unavailable");
                return result;
            }
        };
    }
}
