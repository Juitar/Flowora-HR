package com.flowora.hr.modules.ai.service;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class AiMetrics {
    private final MeterRegistry registry;

    public void firstByte(String module, long nanos) {
        timer("flowora.ai.stream.first_byte", module, "STREAMING").record(Duration.ofNanos(Math.max(0, nanos)));
    }

    public void completed(String module, String status, long nanos) {
        timer("flowora.ai.stream.duration", module, safe(status)).record(Duration.ofNanos(Math.max(0, nanos)));
        registry.counter("flowora.ai.stream.completions", "module", safe(module), "status", safe(status)).increment();
    }

    public void reconnect(String module) { counter("flowora.ai.stream.reconnects", module); }
    public void cancel(String module) { counter("flowora.ai.stream.cancellations", module); }
    public void draftAdopted(String module) { counter("flowora.ai.draft.adoptions", module); }
    public void toolFailure(String module, String tool, String status) {
        registry.counter("flowora.ai.tool.failures", "module", safe(module), "tool", safe(tool), "status", safe(status)).increment();
    }

    private void counter(String name, String module) { registry.counter(name, "module", safe(module)).increment(); }
    private Timer timer(String name, String module, String status) {
        return registry.timer(name, "module", safe(module), "status", safe(status));
    }
    private String safe(String value) { return value == null || value.isBlank() ? "unknown" : value; }
}
