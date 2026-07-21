package com.flowora.hr.modules.employee.controller;
import com.flowora.hr.common.config.SecurityConfig; import com.flowora.hr.common.exception.GlobalExceptionHandler;
import com.flowora.hr.modules.employee.service.*; import com.flowora.hr.modules.employee.vo.*;
import org.junit.jupiter.api.Test; import org.springframework.beans.factory.annotation.Autowired; import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import; import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean; import org.springframework.test.web.servlet.MockMvc;
import java.util.*; import static org.mockito.ArgumentMatchers.any; import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*; import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(EmployeeController.class) @Import({SecurityConfig.class,GlobalExceptionHandler.class})
class EmployeeControllerTest {
 @Autowired MockMvc mockMvc; @MockitoBean EmployeeQueryService queryService; @MockitoBean EmployeeApplicationService applicationService; @MockitoBean EmployeeIoService ioService;
 @Test @WithMockUser(authorities="emp:detail:view") void returnsStandardPageShape() throws Exception {when(queryService.page(any())).thenReturn(new EmployeePageVO(0,1,20,List.of(),new FieldPermissionsVO(Set.of(),Set.of(),Set.of(),Set.of())));mockMvc.perform(get("/api/v1/employees")).andExpect(status().isOk()).andExpect(jsonPath("$.data.pageSize").value(20)).andExpect(jsonPath("$.data.records").isArray());}
 @Test @WithMockUser(authorities="emp:detail:view") void serializesLargeEmployeeIdAsString() throws Exception {long id=390000000000020001L;when(queryService.detail(id)).thenReturn(new EmployeeDetailVO(id,"E20250001",id,"ACTIVE",1,java.time.LocalDate.now(),1,0,null,null,null));mockMvc.perform(get("/api/v1/employees/{id}",id)).andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(String.valueOf(id))).andExpect(jsonPath("$.data.userId").value(String.valueOf(id)));}
 @Test @WithMockUser void rejectsMissingAuthority() throws Exception {mockMvc.perform(get("/api/v1/employees")).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(202001));}
 @Test @WithMockUser(authorities="emp:detail:view") void validatesPageSize() throws Exception {mockMvc.perform(get("/api/v1/employees").param("pageSize","0")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(200400));}
}
