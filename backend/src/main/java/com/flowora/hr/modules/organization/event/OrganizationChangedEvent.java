package com.flowora.hr.modules.organization.event;

public record OrganizationChangedEvent(
        String eventId,
        String eventType,
        String organizationVersion,
        String payload
) {
}
