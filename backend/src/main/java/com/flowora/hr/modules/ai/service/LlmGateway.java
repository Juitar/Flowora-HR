package com.flowora.hr.modules.ai.service;
import java.util.function.Consumer;
public interface LlmGateway { void stream(String requestId,String prompt,Consumer<String> onDelta,Consumer<Throwable> onError,Runnable onComplete); }
