package com.flowora.hr.modules.organization.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.organization.entity.OrganizationEventOutbox;
import com.flowora.hr.modules.organization.mapper.OrganizationEventOutboxMapper;
import com.flowora.hr.modules.organization.service.OrganizationOutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrganizationOutboxServiceImpl implements OrganizationOutboxService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private final OrganizationEventOutboxMapper outboxMapper;
    private final ObjectMapper objectMapper;

    @Override
    public void recordChange(String eventType, String organizationVersion, LocalDateTime effectiveTime,
                             Collection<Long> departmentIds, Collection<Long> employeeIds,
                             String requestId, long operatorId) {
        String eventId = "evt-org-" + UUID.randomUUID();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("eventId", eventId);
        payload.put("eventType", eventType);
        payload.put("organizationVersion", organizationVersion);
        payload.put("effectiveTime", effectiveTime.atZone(BUSINESS_ZONE).toOffsetDateTime());
        payload.put("departmentIds", departmentIds);
        payload.put("employeeIds", employeeIds);
        payload.put("occurredAt", LocalDateTime.now(BUSINESS_ZONE).atZone(BUSINESS_ZONE).toOffsetDateTime());
        payload.put("requestId", requestId);
        payload.put("operatorId", operatorId);

        OrganizationEventOutbox outbox = new OrganizationEventOutbox();
        outbox.setEventId(eventId);
        outbox.setEventType(eventType);
        outbox.setOrganizationVersion(organizationVersion);
        outbox.setPayload(toJson(payload));
        outbox.setStatus("PENDING");
        outbox.setRetryCount(0);
        outbox.setCreatorId(operatorId);
        outbox.setUpdaterId(operatorId);
        outboxMapper.insert(outbox);
    }

    private String toJson(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize organization event", exception);
        }
    }
}
