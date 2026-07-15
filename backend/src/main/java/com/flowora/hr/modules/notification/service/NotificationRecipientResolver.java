package com.flowora.hr.modules.notification.service;

import java.util.Optional;

/** Authentication/account module implements this contract when account contacts are available. */
public interface NotificationRecipientResolver {
    Optional<String> emailOf(Long userId);
}
