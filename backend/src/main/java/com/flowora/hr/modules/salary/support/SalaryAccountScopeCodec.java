package com.flowora.hr.modules.salary.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;

import java.util.ArrayList;
import java.util.List;

public final class SalaryAccountScopeCodec {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private SalaryAccountScopeCodec() {
    }

    public static List<String> decode(String value) {
        try {
            JsonNode root = MAPPER.readTree(value);
            if (root == null || !root.isArray()) throw invalid();
            List<String> result = new ArrayList<>();
            for (JsonNode item : root) {
                String identifier = item.asText();
                if (!identifier.matches("[1-9]\\d*")) throw invalid();
                result.add(identifier);
            }
            return List.copyOf(result);
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw invalid();
        }
    }

    public static List<String> decodeOrEmpty(String value) {
        try {
            return decode(value);
        } catch (BusinessException exception) {
            return List.of();
        }
    }

    private static BusinessException invalid() {
        return new BusinessException(2_08_001, "薪资账套适用范围数据损坏");
    }
}
