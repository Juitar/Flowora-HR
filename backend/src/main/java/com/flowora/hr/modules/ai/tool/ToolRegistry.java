package com.flowora.hr.modules.ai.tool;
import org.springframework.stereotype.Component; import java.util.*; import java.util.stream.Collectors;
@Component public class ToolRegistry { private final Map<String,BusinessTool> tools; public ToolRegistry(List<BusinessTool> tools){this.tools=tools.stream().collect(Collectors.toUnmodifiableMap(BusinessTool::code,t->t,(a,b)->{throw new IllegalStateException("重复 AI 工具: "+a.code());}));} public Collection<String> codes(){return tools.keySet();} }
