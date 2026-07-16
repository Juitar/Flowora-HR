package com.flowora.hr.modules.ai.service;
import java.util.function.Consumer;
public interface LlmGateway {
    void stream(String requestId, String prompt, Consumer<String> onDelta, Consumer<Throwable> onError, Runnable onComplete);

    default void streamWithEvents(String requestId, String prompt, Consumer<Delta> onDelta,
                                  Consumer<Throwable> onError, Runnable onComplete) {
        stream(requestId, prompt, content -> onDelta.accept(new Delta(content, Delta.Type.ANSWER)), onError, onComplete);
    }

    record Delta(String content, Type type) {
        public enum Type { THINKING, ANSWER }
    }
}
