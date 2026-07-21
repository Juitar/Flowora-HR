package com.flowora.hr.integration.notification;

import com.flowora.hr.modules.auth.dto.AccountContact;
import com.flowora.hr.modules.auth.service.AccountContactQueryService;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthNotificationRecipientResolverTests {
    @Test
    void resolvesTrimmedEmailForUsableAccount() {
        AccountContactQueryService contacts = mock(AccountContactQueryService.class);
        when(contacts.findByUserId(10L)).thenReturn(Optional.of(
                new AccountContact(10L, " employee@example.com ", "13800000000", "ACTIVE")));

        assertThat(new AuthNotificationRecipientResolver(contacts).emailOf(10L))
                .contains("employee@example.com");
    }

    @Test
    void rejectsDisabledAccountAndBlankEmail() {
        AccountContactQueryService contacts = mock(AccountContactQueryService.class);
        when(contacts.findByUserId(10L)).thenReturn(Optional.of(
                new AccountContact(10L, "employee@example.com", null, "DISABLED")));
        when(contacts.findByUserId(11L)).thenReturn(Optional.of(
                new AccountContact(11L, " ", null, "ACTIVE")));
        AuthNotificationRecipientResolver resolver = new AuthNotificationRecipientResolver(contacts);

        assertThat(resolver.emailOf(10L)).isEmpty();
        assertThat(resolver.emailOf(11L)).isEmpty();
    }
}
