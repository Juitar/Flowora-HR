package com.flowora.hr.modules.process.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.flowora.hr.modules.process.entity.ProcessCallbackEvent;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

@Component
public class ProcessCallbackPayloadIntegrity {
    private final ObjectMapper objectMapper;

    public ProcessCallbackPayloadIntegrity(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper.copy().disable(SerializationFeature.INDENT_OUTPUT);
    }

    public String serialize(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("审批完成事件载荷序列化失败", exception);
        }
    }

    public String hash(String payloadJson) {
        if (payloadJson == null || payloadJson.isBlank()) {
            throw new IllegalStateException("审批完成事件载荷为空");
        }
        try {
            JsonNode canonicalPayload = canonicalize(objectMapper.readTree(payloadJson));
            byte[] canonicalBytes = objectMapper.writeValueAsBytes(canonicalPayload);
            return sha256(canonicalBytes);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("审批完成事件载荷不是合法 JSON", exception);
        }
    }

    public boolean matches(ProcessCallbackEvent event) {
        return event != null && event.getPayloadHash() != null
                && event.getPayloadHash().equals(hash(event.getPayloadJson()));
    }

    public void verify(ProcessCallbackEvent event) {
        if (!matches(event)) {
            throw new IllegalStateException("审批完成事件载荷哈希校验失败");
        }
    }

    public String trustedLegacyHash(ProcessCallbackEvent event) {
        ProcessCallbackCompletedEvent payload = deserialize(event.getPayloadJson());
        if (!Objects.equals(event.getEventId(), payload.eventId())
                || !Objects.equals(event.getInstanceId(), payload.processInstanceId())
                || !Objects.equals(event.getBusinessModule(), payload.businessModule())
                || !Objects.equals(event.getBusinessId(), payload.businessId())
                || !Objects.equals(event.getResult(), payload.result())
                || !Objects.equals(event.getCallbackKey(), payload.callbackKey())
                || payload.schemaVersion() != 1
                || !"approval-center".equals(payload.producer())) {
            throw new IllegalStateException("审批完成事件载荷与不可变事件标识不一致");
        }
        String reconstructedLegacyHash = sha256(
                serialize(payload).getBytes(StandardCharsets.UTF_8));
        if (!Objects.equals(event.getPayloadHash(), reconstructedLegacyHash)) {
            throw new IllegalStateException("审批完成事件历史哈希不能由完整载荷重建");
        }
        return hash(event.getPayloadJson());
    }

    private String sha256(byte[] value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("缺少 SHA-256 算法", exception);
        }
    }

    private ProcessCallbackCompletedEvent deserialize(String payloadJson) {
        try {
            return objectMapper.readValue(payloadJson, ProcessCallbackCompletedEvent.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("审批完成事件载荷无法解析", exception);
        }
    }

    private JsonNode canonicalize(JsonNode node) {
        if (node == null || node.isNull() || node.isValueNode()) return node;
        if (node.isArray()) {
            ArrayNode result = objectMapper.createArrayNode();
            node.forEach(child -> result.add(canonicalize(child)));
            return result;
        }
        ObjectNode result = objectMapper.createObjectNode();
        List<String> fieldNames = new ArrayList<>();
        node.fieldNames().forEachRemaining(fieldNames::add);
        fieldNames.stream().sorted()
                .forEach(name -> result.set(name, canonicalize(node.get(name))));
        return result;
    }
}
