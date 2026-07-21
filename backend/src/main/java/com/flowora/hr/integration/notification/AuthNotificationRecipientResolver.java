package com.flowora.hr.integration.notification;

import com.flowora.hr.modules.auth.model.AccountStatus;
import com.flowora.hr.modules.auth.service.AccountContactQueryService;
import com.flowora.hr.modules.notification.service.NotificationRecipientResolver;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class AuthNotificationRecipientResolver implements NotificationRecipientResolver {
    private final AccountContactQueryService contacts;

    public AuthNotificationRecipientResolver(AccountContactQueryService contacts) {
        this.contacts = contacts;
    }

    @Override
    public Optional<String> emailOf(Long userId) {
        return contacts.findByUserId(userId)
                .filter(contact -> !AccountStatus.DISABLED.name().equals(contact.accountStatus()))
                .map(contact -> contact.email() == null ? "" : contact.email().trim())
                .filter(email -> !email.isEmpty());
    }
}
