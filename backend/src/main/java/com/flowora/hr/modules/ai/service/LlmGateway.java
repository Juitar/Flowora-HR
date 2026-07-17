package com.flowora.hr.modules.ai.service;
import java.util.function.Consumer;
import java.util.Optional;
public interface LlmGateway {
    void stream(String requestId, String prompt, Consumer<String> onDelta, Consumer<Throwable> onError, Runnable onComplete);

    default void streamWithEvents(String requestId, String prompt, Consumer<Delta> onDelta,
                                  Consumer<Throwable> onError, Runnable onComplete) {
        stream(requestId, prompt, content -> onDelta.accept(new Delta(content, Delta.Type.ANSWER)), onError, onComplete);
    }

    default void streamWithSystemEvents(String requestId, String systemPrompt, String userPrompt,
                                        Consumer<Delta> onDelta, Consumer<Throwable> onError, Runnable onComplete) {
        streamWithEvents(requestId, "[System instructions]\\n" + systemPrompt + "\\n\\n[User message]\\n" + userPrompt,
                onDelta, onError, onComplete);
    }

    default Optional<String> complete(String requestId, String systemPrompt, String userPrompt) {
        return Optional.empty();
    }

    record Delta(String content, Type type) {
        public enum Type { THINKING, ANSWER }
    }
}
