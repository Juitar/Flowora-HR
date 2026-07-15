package com.flowora.hr.modules.process.service;

import com.flowora.hr.modules.process.definition.ProcessDefinitionRegistry;
import com.flowora.hr.modules.process.routing.ProcessRoutingService;
import com.flowora.hr.modules.process.vo.ProcessDefinitionVO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProcessDefinitionQueryService {
    private final ProcessDefinitionRegistry definitions;
    private final ProcessRoutingService routingService;
    private final ProcessBusinessCallbackRegistry callbackRegistry;

    public ProcessDefinitionQueryService(ProcessDefinitionRegistry definitions,
                                         ProcessRoutingService routingService,
                                         ProcessBusinessCallbackRegistry callbackRegistry) {
        this.definitions = definitions;
        this.routingService = routingService;
        this.callbackRegistry = callbackRegistry;
    }

    public List<ProcessDefinitionVO> list() {
        return definitions.all().stream().map(definition -> new ProcessDefinitionVO(
                definition.processType(), definition.displayName(),
                routingService.isRouteAvailable(definition) && callbackRegistry.isAvailable(definition),
                definition.nodes().stream().map(node -> new ProcessDefinitionVO.NodeVO(
                        node.key(), node.name(), node.approverSource().name())).toList()
        )).toList();
    }
}
