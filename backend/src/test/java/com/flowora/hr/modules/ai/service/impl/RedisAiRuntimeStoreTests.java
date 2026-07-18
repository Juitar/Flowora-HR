package com.flowora.hr.modules.ai.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.ai.service.AiRuntimeStore;
import com.flowora.hr.modules.ai.service.AiStreamEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisAiRuntimeStoreTests {
    @Mock private StringRedisTemplate redis;
    @Mock private ListOperations<String, String> lists;
    @Mock private ValueOperations<String, String> values;
    @Mock private com.flowora.hr.modules.ai.service.AiRuntimeSettings settings;
    private RedisAiRuntimeStore store;

    @BeforeEach
    void setUp() {
        store = new RedisAiRuntimeStore(redis, new ObjectMapper(), settings);
    }

    @Test
    void cachesAndReadsRecordBasedStreamEvents() {
        when(redis.opsForList()).thenReturn(lists);
        when(settings.recoveryWindow()).thenReturn(java.time.Duration.ofSeconds(30));
        AiStreamEvent event = new AiStreamEvent(12L, 11L, 1L, "request-1", 2, "STREAMING",
                "content", "ANSWER", null, null, null, List.of("PARTIAL_DATA"));

        store.cacheEvent(12L, "content.delta", event);

        ArgumentCaptor<String> payload = ArgumentCaptor.forClass(String.class);
        verify(lists).rightPush(anyString(), payload.capture());
        when(lists.range("ai:stream-events:12", 0, -1)).thenReturn(List.of(payload.getValue()));

        List<AiRuntimeStore.CachedStreamEvent> replayed = store.eventsAfter(12L, 1);

        assertEquals(1, replayed.size());
        assertEquals("content.delta", replayed.getFirst().eventName());
        assertEquals(event, replayed.getFirst().event());
    }

    @Test
    void remembersAndConsumesOneTimePrefillToken() {
        when(redis.opsForValue()).thenReturn(values);
        when(values.getAndDelete("ai:draft:prefill:hash-1")).thenReturn("9");

        store.rememberPrefill("hash-1", 9L);
        assertEquals(9L, store.consumePrefill("hash-1"));

        verify(values).set("ai:draft:prefill:hash-1", "9", java.time.Duration.ofMinutes(15));
        verify(values).getAndDelete("ai:draft:prefill:hash-1");
    }
}
