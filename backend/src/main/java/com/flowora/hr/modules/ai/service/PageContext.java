package com.flowora.hr.modules.ai.service;

import java.util.Map;

public record PageContext(String route, String module, String pageName, Map<String, Object> entity,
                          Map<String, Object> selection, Map<String, Object> uiState, Integer contextVersion) {
    public static PageContext legacy(String route) {
        return new PageContext(route, null, null, null, null, Map.of(), 0);
    }
}
