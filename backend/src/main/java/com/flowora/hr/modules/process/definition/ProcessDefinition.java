package com.flowora.hr.modules.process.definition;

import java.util.List;

public record ProcessDefinition(
        String processType,
        String displayName,
        List<ApprovalNodeDefinition> nodes,
        boolean businessCallbackRequired
) {
    public ProcessDefinition {
        nodes = List.copyOf(nodes);
        if (nodes.isEmpty()) throw new IllegalArgumentException("流程至少需要一个审批节点");
    }

    public int nodeIndex(String nodeKey) {
        for (int index = 0; index < nodes.size(); index++) {
            if (nodes.get(index).key().equals(nodeKey)) return index;
        }
        return -1;
    }
}
