package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.transfer.constant.TransferErrorCode;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CurrentUserTransferActorProviderTests {
    @Test
    void exposesCurrentAccountEmployeeAndAuthorities() {
        CurrentUserProvider users = mock(CurrentUserProvider.class);
        when(users.currentUser()).thenReturn(new CurrentUser(
                9001L, 3001L, "E3001", Set.of("emp-flow:onboarding:create")));
        CurrentUserTransferActorProvider provider = new CurrentUserTransferActorProvider(users);

        assertThat(provider.userId()).isEqualTo(9001L);
        assertThat(provider.employeeId()).isEqualTo(3001L);
        assertThat(provider.hasAuthority("emp-flow:onboarding:create")).isTrue();
        assertThat(provider.hasAuthority("emp-flow:resignation:create")).isFalse();
    }

    @Test
    void supportsWildcardAuthorityFromSharedCurrentUser() {
        CurrentUserProvider users = mock(CurrentUserProvider.class);
        when(users.currentUser()).thenReturn(new CurrentUser(9001L, 3001L, "E3001", Set.of("*")));

        assertThat(new CurrentUserTransferActorProvider(users)
                .hasAuthority("emp-flow:job-transfer:create")).isTrue();
    }

    @Test
    void rejectsMissingAccountIdentity() {
        CurrentUserProvider users = mock(CurrentUserProvider.class);
        when(users.currentUser()).thenReturn(new CurrentUser(null, 3001L, "E3001", Set.of()));

        assertCallerInvalid(() -> new CurrentUserTransferActorProvider(users).userId());
    }

    @Test
    void rejectsAccountWithoutEmployeeBinding() {
        CurrentUserProvider users = mock(CurrentUserProvider.class);
        when(users.currentUser()).thenReturn(new CurrentUser(9001L, null, "admin", Set.of()));

        assertCallerInvalid(() -> new CurrentUserTransferActorProvider(users).employeeId());
    }

    @Test
    void rejectsMissingCurrentUser() {
        CurrentUserProvider users = mock(CurrentUserProvider.class);
        when(users.currentUser()).thenReturn(null);

        assertCallerInvalid(() -> new CurrentUserTransferActorProvider(users).hasAuthority("permission"));
    }

    private void assertCallerInvalid(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(TransferErrorCode.CALLER_INVALID));
    }
}
