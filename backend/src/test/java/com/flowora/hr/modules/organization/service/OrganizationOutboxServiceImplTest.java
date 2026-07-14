package com.flowora.hr.modules.organization.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.organization.entity.OrganizationEventOutbox;
import com.flowora.hr.modules.organization.mapper.OrganizationEventOutboxMapper;
import com.flowora.hr.modules.organization.service.impl.OrganizationOutboxServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OrganizationOutboxServiceImplTest {
    @Mock
    private OrganizationEventOutboxMapper mapper;

    @Test
    void recordsPendingEventWithVersionRequestAndOperator() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
        OrganizationOutboxServiceImpl service = new OrganizationOutboxServiceImpl(mapper, objectMapper);

        service.recordChange("DEPARTMENT_MOVED", "org-43", LocalDateTime.of(2026, 7, 14, 12, 0),
                Set.of(10L, 20L), Set.of(), "request-1", 9001L);

        ArgumentCaptor<OrganizationEventOutbox> captor = ArgumentCaptor.forClass(OrganizationEventOutbox.class);
        verify(mapper).insert(captor.capture());
        OrganizationEventOutbox outbox = captor.getValue();
        JsonNode payload = objectMapper.readTree(outbox.getPayload());
        assertEquals("PENDING", outbox.getStatus());
        assertEquals("org-43", outbox.getOrganizationVersion());
        assertEquals("request-1", payload.get("requestId").asText());
        assertEquals(9001L, payload.get("operatorId").asLong());
        assertTrue(outbox.getEventId().startsWith("evt-org-"));
    }
}
