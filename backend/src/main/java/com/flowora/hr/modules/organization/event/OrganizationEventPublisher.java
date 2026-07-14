package com.flowora.hr.modules.organization.event;

public interface OrganizationEventPublisher {
    void publish(OrganizationChangedEvent event);
}
