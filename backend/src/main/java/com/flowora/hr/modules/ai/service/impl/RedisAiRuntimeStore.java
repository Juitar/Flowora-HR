package com.flowora.hr.modules.ai.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.ai.service.AiRuntimeStore;
import com.flowora.hr.modules.ai.service.AiRuntimeSettings;
import com.flowora.hr.modules.ai.service.AiStreamEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Component
@RequiredArgsConstructor
public class RedisAiRuntimeStore implements AiRuntimeStore {
    private static final Duration SESSION_CREATE_TTL = Duration.ofHours(24);
    private static final Duration SESSION_RUN_TTL = Duration.ofMinutes(30);
    private static final Duration CANCEL_TTL = Duration.ofMinutes(30);
    private static final Duration PREFILL_TTL = Duration.ofMinutes(15);
    private static final DefaultRedisScript<Long> RELEASE_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get',KEYS[1]) == ARGV[1] then return redis.call('del',KEYS[1]) else return 0 end", Long.class);
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final AiRuntimeSettings settings;

    @Override
    public Long findCreatedSession(Long userId, String requestId) {
        String value = redis.opsForValue().get(createKey(userId, requestId));
        return value == null ? null : Long.valueOf(value);
    }

    @Override
    public void rememberCreatedSession(Long userId, String requestId, Long sessionId) {
        redis.opsForValue().set(createKey(userId, requestId), sessionId.toString(), SESSION_CREATE_TTL);
    }

    @Override
    public boolean acquireSessionCreation(Long userId, String requestId, String token) {
        return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(createLockKey(userId, requestId), token, Duration.ofSeconds(15)));
    }

    @Override
    public void releaseSessionCreation(Long userId, String requestId, String token) {
        redis.execute(RELEASE_SCRIPT, List.of(createLockKey(userId, requestId)), token);
    }

    @Override
    public boolean acquireSessionRun(Long sessionId, String token) {
        return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(runKey(sessionId), token, SESSION_RUN_TTL));
    }

    @Override
    public void releaseSessionRun(Long sessionId, String token) {
        redis.execute(RELEASE_SCRIPT, List.of(runKey(sessionId)), token);
    }

    @Override
    public void cacheEvent(Long messageId, String eventName, AiStreamEvent event) {
        try {
            String key = streamKey(messageId);
            redis.opsForList().rightPush(key, objectMapper.writeValueAsString(new CachedStreamEvent(eventName, event)));
            redis.expire(key, settings.recoveryWindow());
        } catch (Exception exception) {
            throw new IllegalStateException("AI 流事件缓存失败", exception);
        }
    }

    @Override
    public List<CachedStreamEvent> eventsAfter(Long messageId, int sequence) {
        List<String> values = redis.opsForList().range(streamKey(messageId), 0, -1);
        if (values == null) return List.of();
        return values.stream().map(this::readEvent).filter(value -> value.event().sequence() > sequence).toList();
    }

    @Override
    public void markCancelled(Long messageId) {
        redis.opsForValue().set(cancelKey(messageId), "1", CANCEL_TTL);
    }

    @Override
    public boolean isCancelled(Long messageId) {
        return Boolean.TRUE.equals(redis.hasKey(cancelKey(messageId)));
    }

    @Override
    public void markStreamAttached(Long messageId, String requestId) {
        redis.opsForValue().set(streamSubscriptionKey(messageId), requestId, settings.recoveryWindow());
    }

    @Override
    public void clearStreamAttached(Long messageId) {
        redis.delete(streamSubscriptionKey(messageId));
    }

    @Override
    public void rememberPrefill(String tokenHash, Long draftId) {
        redis.opsForValue().set(prefillKey(tokenHash), draftId.toString(), PREFILL_TTL);
    }

    @Override
    public Long consumePrefill(String tokenHash) {
        String value = redis.opsForValue().getAndDelete(prefillKey(tokenHash));
        return value == null ? null : Long.valueOf(value);
    }

    private CachedStreamEvent readEvent(String value) {
        try { return objectMapper.readValue(value, CachedStreamEvent.class); }
        catch (Exception exception) { throw new IllegalStateException("AI 流事件解析失败", exception); }
    }

    private String createKey(Long userId, String requestId) { return "ai:session-create:" + userId + ":" + requestId; }
    private String createLockKey(Long userId, String requestId) { return "ai:session-create-lock:" + userId + ":" + requestId; }
    private String runKey(Long sessionId) { return "ai:session-run:" + sessionId; }
    private String streamKey(Long messageId) { return "ai:stream-events:" + messageId; }
    private String cancelKey(Long messageId) { return "ai:cancel:" + messageId; }
    private String streamSubscriptionKey(Long messageId) { return "ai:stream:" + messageId; }
    private String prefillKey(String tokenHash) { return "ai:draft:prefill:" + tokenHash; }
}
