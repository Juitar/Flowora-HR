package com.flowora.hr.modules.organization.event;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SpringOrganizationEventPublisher implements OrganizationEventPublisher {
    private final ApplicationEventPublisher publisher;

    @Override
    public void publish(OrganizationChangedEvent event) {
        publisher.publishEvent(event);
    }
}
