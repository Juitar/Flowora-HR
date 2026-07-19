package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.employee.vo.EmployeeListItemVO;
import com.flowora.hr.modules.employee.vo.EmployeePageVO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeeReadToolsTests {
    private final ObjectMapper json = new ObjectMapper();
    private final CurrentUser manager = new CurrentUser(1L, 7L, "manager", Set.of("emp:detail:view"));

    @Test
    void returnsAtMostFiveScopedCandidatesAndOnlyControlledRoutes() throws Exception {
        EmployeeQueryService employees = mock(EmployeeQueryService.class);
        EmployeeListItemVO first = new EmployeeListItemVO();
        first.setId(101L); first.setEmployeeNo("E001"); first.setName("张三"); first.setDepartmentName("研发部");
        when(employees.page(any())).thenReturn(new EmployeePageVO(1, 1, 5, List.of(first), null));
        BusinessTool tool = new EmployeeReadTools.SearchTool(employees, json);

        BusinessTool.ToolResult result = tool.execute(manager, json.readTree("{\"keyword\":\"张三\"}"));

        assertEquals("SUCCESS", result.status());
        assertEquals(1, result.data().path("candidates").size());
        assertEquals(5, tool.maxResults());
        assertEquals("/organization/employees?employeeId=101", result.data().path("candidates").get(0).path("route").asText());
        assertTrue(result.data().path("candidates").get(0).path("phone").isMissingNode());
        verify(employees).page(any());
    }

    @Test
    void passesAOneCharacterNameFragmentToTheScopedFuzzyQuery() throws Exception {
        EmployeeQueryService employees = mock(EmployeeQueryService.class);
        when(employees.page(any())).thenReturn(new EmployeePageVO(0, 1, 5, List.of(), null));
        BusinessTool tool = new EmployeeReadTools.SearchTool(employees, json);

        BusinessTool.ToolResult result = tool.execute(manager, json.readTree("{\"keyword\":\"方\"}"));

        assertEquals("方", result.data().path("keyword").asText());
        verify(employees).page(org.mockito.ArgumentMatchers.argThat(query -> "方".equals(query.keyword())));
    }
}
