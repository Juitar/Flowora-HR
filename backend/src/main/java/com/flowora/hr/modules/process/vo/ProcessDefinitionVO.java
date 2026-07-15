package com.flowora.hr.modules.process.vo;

import java.util.List;

public record ProcessDefinitionVO(
        String processType,
        String displayName,
        boolean available,
        List<NodeVO> nodes
) {
    public record NodeVO(String key, String name, String approverSource) {
    }
}
