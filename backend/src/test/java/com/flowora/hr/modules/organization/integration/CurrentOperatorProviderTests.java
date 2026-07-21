package com.flowora.hr.modules.organization.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CurrentOperatorProviderTests {
    @Test
    void returnsUserIdFromSharedCurrentUser() {
        CurrentUserProvider users = mock(CurrentUserProvider.class);
        when(users.currentUser()).thenReturn(new CurrentUser(9001L, 1001L, "E1001", Set.of()));

        assertThat(new CurrentOperatorProvider(users).operatorId()).isEqualTo(9001L);
    }

    @Test
    void rejectsCurrentUserWithoutUserId() {
        CurrentUserProvider users = mock(CurrentUserProvider.class);
        when(users.currentUser()).thenReturn(new CurrentUser(null, 1001L, "E1001", Set.of()));

        assertThatThrownBy(() -> new CurrentOperatorProvider(users).operatorId())
                .isInstanceOf(BusinessException.class);
    }
}
