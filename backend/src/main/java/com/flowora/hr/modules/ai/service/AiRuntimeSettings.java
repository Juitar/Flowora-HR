package com.flowora.hr.modules.ai.service;

import com.flowora.hr.modules.system.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AiRuntimeSettings {
    private final SystemConfigService configs;

    public boolean enabled() { return bool("ai.enabled", true); }
    public Duration modelTimeout() { return durationMillis("ai.model.timeout-ms", 10_000); }
    public int maxToolRounds() { return integer("ai.tool.max-rounds", 2, 1, 5); }
    public int maxToolCalls() { return integer("ai.tool.max-calls", 3, 1, 10); }
    public Duration toolCallTimeout() { return durationMillis("ai.tool.per-call-timeout-ms", 3_000); }
    public Duration totalToolTimeout() { return durationMillis("ai.tool.total-timeout-ms", 6_000); }
    public Duration recoveryWindow() { return Duration.ofSeconds(integer("ai.stream.recovery-window-seconds", 30, 5, 300)); }
    public int contextMaxChars() { return integer("ai.context.max-chars", 16_384, 1_024, 65_536); }
    public Set<String> sensitiveKeys() {
        String defaults = "password,captcha,token,secret,authorization,credential,idcard,identity,bank,salary,phone,email,attachment,fileurl";
        return Arrays.stream(configs.getString("ai.context.sensitive-keys", defaults).split(","))
                .map(String::trim).map(String::toLowerCase).filter(value -> !value.isBlank()).collect(Collectors.toUnmodifiableSet());
    }

    private boolean bool(String key, boolean fallback) {
        return Boolean.parseBoolean(configs.getString(key, Boolean.toString(fallback)));
    }

    private Duration durationMillis(String key, long fallback) {
        return Duration.ofMillis(integer(key, Math.toIntExact(fallback), 100, 120_000));
    }

    private int integer(String key, int fallback, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(configs.getString(key, Integer.toString(fallback))))); }
        catch (RuntimeException ignored) { return fallback; }
    }
}
