package com.flowora.hr.modules.organization.controller;

import com.flowora.hr.common.config.SecurityConfig;
import com.flowora.hr.common.exception.GlobalExceptionHandler;
import com.flowora.hr.modules.organization.service.OrganizationCommandService;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import com.flowora.hr.modules.organization.vo.OrganizationTreeVO;
import com.flowora.hr.modules.organization.vo.OrganizationNodeVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrganizationController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class OrganizationControllerTest {
    @Autowired private MockMvc mockMvc;
    @MockitoBean private OrganizationQueryService queryService;
    @MockitoBean private OrganizationCommandService commandService;

    @Test
    @WithMockUser(authorities = "org:tree:view")
    void returnsOrganizationTreeForAuthorizedUser() throws Exception {
        when(queryService.tree(any(), any(Integer.class), any(Boolean.class), any(), any(), any()))
                .thenReturn(new OrganizationTreeVO(List.of(), "org-8"));

        mockMvc.perform(get("/api/v1/organization/tree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.dataVersion").value("org-8"));
    }

    @Test
    @WithMockUser(authorities = "org:tree:view")
    void serializesLargeOrganizationNodeIdsAsStrings() throws Exception {
        long id = 310000000000000001L;
        OrganizationNodeVO node = new OrganizationNodeVO(id, "DEPARTMENT", id, null, "总部", "HQ", null,
                null, null, null, null, null, false, 0, 1, 1, false, 0, 0, 0, List.of());
        when(queryService.tree(any(), any(Integer.class), any(Boolean.class), any(), any(), any()))
                .thenReturn(new OrganizationTreeVO(List.of(node), "org-8"));

        mockMvc.perform(get("/api/v1/organization/tree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nodes[0].nodeId").value(String.valueOf(id)))
                .andExpect(jsonPath("$.data.nodes[0].businessId").value(String.valueOf(id)));
    }

    @Test
    @WithMockUser
    void rejectsUserWithoutTreeAuthority() throws Exception {
        mockMvc.perform(get("/api/v1/organization/tree"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(202001));
    }

    @Test
    @WithMockUser(authorities = "org:tree:view")
    void rejectsUnknownLoadModeWithDomainError() throws Exception {
        mockMvc.perform(get("/api/v1/organization/tree").param("loadMode", "UNKNOWN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(203026));
    }

    @Test
    @WithMockUser(authorities = "org:dept:view")
    void validatesNonEmptyDepartmentIds() throws Exception {
        mockMvc.perform(post("/api/v1/organization/validate")
                        .contentType("application/json")
                        .content("{\"departmentIds\":[],\"positionIds\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(200400));
    }
}
