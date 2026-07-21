package com.flowora.hr.modules.file;

import com.flowora.hr.common.config.SecurityConfig;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.modules.file.controller.FileAttachmentController;
import com.flowora.hr.modules.file.entity.FileAttachment;
import com.flowora.hr.modules.file.service.FileAttachmentApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FileAttachmentController.class)
@Import(SecurityConfig.class)
class FileAttachmentControllerMvcTests {
    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private FileAttachmentApplicationService files;

    @MockitoBean
    private PermissionGuard permissions;

    @Test
    void rejectsAnonymousDownloadRequest() throws Exception {
        mvc.perform(get("/api/files/1/download-url"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "employee-10")
    void uploadsMultipartFileWithTheClientRequestId() throws Exception {
        FileAttachment attachment = new FileAttachment();
        attachment.setId(321000000000000001L); attachment.setOriginalName("leave-proof.pdf");
        when(files.upload(eq("request-9"), any(), eq("LEAVE_PROOF"), eq(5L), eq("PRIVATE"))).thenReturn(attachment);
        MockMultipartFile file = new MockMultipartFile("file", "leave-proof.pdf", "application/pdf", "file".getBytes());

        mvc.perform(multipart("/api/files/upload")
                        .file(file)
                        .header("X-Request-Id", "request-9")
                        .param("businessType", "LEAVE_PROOF")
                        .param("businessId", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").value("321000000000000001"));

        verify(files).upload(eq("request-9"), any(), eq("LEAVE_PROOF"), eq(5L), eq("PRIVATE"));
    }
}
