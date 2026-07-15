package com.flowora.hr.modules.process.service;

import com.flowora.hr.modules.process.port.ProcessOutboxConsumer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProcessOutboxConsumerRegistryTests {
    @Test
    void indexesConsumersByTheirExplicitEventTypes() {
        ProcessOutboxConsumer consumer = consumer("PROCESS_TASK_URGED", "PROCESS_TASK_ESCALATED");

        ProcessOutboxConsumerRegistry registry = new ProcessOutboxConsumerRegistry(List.of(consumer));

        assertThat(registry.supportedEventTypes())
                .containsExactlyInAnyOrder("PROCESS_TASK_URGED", "PROCESS_TASK_ESCALATED");
        assertThat(registry.find("PROCESS_TASK_URGED")).contains(consumer);
        assertThat(registry.find("UNKNOWN")).isEmpty();
    }

    @Test
    void rejectsAmbiguousConsumersForTheSameEventType() {
        ProcessOutboxConsumer first = consumer("PROCESS_TASK_URGED");
        ProcessOutboxConsumer second = consumer("PROCESS_TASK_URGED");

        assertThatThrownBy(() -> new ProcessOutboxConsumerRegistry(List.of(first, second)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PROCESS_TASK_URGED");
    }

    private ProcessOutboxConsumer consumer(String... eventTypes) {
        ProcessOutboxConsumer consumer = mock(ProcessOutboxConsumer.class);
        when(consumer.supportedEventTypes()).thenReturn(Set.of(eventTypes));
        return consumer;
    }
}
