package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.file.entity.FileAttachment;
import com.flowora.hr.modules.file.service.FileAttachmentApplicationService;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FileReadToolsTests {
    private final ObjectMapper json = new ObjectMapper();
    private final CurrentUser user = new CurrentUser(1L, 7L, "employee", Set.of("file:download"));

    @Test
    void readsMetadataByAuthorizedFileIdWithoutReturningTheObjectKey() throws Exception {
        FileAttachmentApplicationService files = mock(FileAttachmentApplicationService.class);
        FileAttachment file = file(101L);
        when(files.get(101L)).thenReturn(file);
        BusinessTool tool = new FileReadTools.MetadataSummaryTool(files, json);

        BusinessTool.ToolResult result = tool.execute(user, json.readTree("{\"fileId\":101}"));

        assertEquals("SUCCESS", result.status());
        assertEquals(101L, result.data().path("files").get(0).path("fileId").asLong());
        assertEquals("contract.pdf", result.data().path("files").get(0).path("name").asText());
        verify(files).get(101L);
    }

    @Test
    void readsOnlyTaskStatusFieldsByAuthorizedFileId() throws Exception {
        FileAttachmentApplicationService files = mock(FileAttachmentApplicationService.class);
        when(files.get(101L)).thenReturn(file(101L));
        BusinessTool tool = new FileReadTools.TaskStatusTool(files, json);

        BusinessTool.ToolResult result = tool.execute(user, json.readTree("{\"fileId\":101}"));

        assertEquals("SUCCESS", result.status());
        assertEquals("READY", result.data().path("files").get(0).path("status").asText());
        assertEquals(3, result.data().path("files").get(0).size());
    }

    private FileAttachment file(Long id) {
        FileAttachment value = new FileAttachment();
        value.setId(id); value.setOriginalName("contract.pdf"); value.setFileExt("pdf"); value.setContentType("application/pdf");
        value.setFileSize(1024L); value.setFileStatus("READY"); value.setObjectKey("must-not-return");
        return value;
    }
}
