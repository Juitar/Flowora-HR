package com.flowora.hr.modules.file.controller;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.modules.file.service.FileAttachmentApplicationService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class FileAttachmentControllerPermissionTests {
    private final FileAttachmentApplicationService files = mock(FileAttachmentApplicationService.class);

    @Test
    void guardsEveryFileCapabilityBeforeCallingTheService() {
        assertDenied(() -> controller("file:upload").bind(1L, "REPORT_EXPORT", 2L));
        assertDenied(() -> controller("file:download").get(1L));
        assertDenied(() -> controller("file:preview").preview(1L));
        assertDenied(() -> controller("file:delete").delete(1L));
        verifyNoInteractions(files);
    }

    private FileAttachmentController controller(String deniedPermission) {
        PermissionGuard permissions = mock(PermissionGuard.class);
        doThrow(new BusinessException(ErrorCodes.FORBIDDEN, "denied"))
                .when(permissions).require(deniedPermission);
        return new FileAttachmentController(files, permissions);
    }

    private void assertDenied(Runnable invocation) {
        assertThatThrownBy(invocation::run).isInstanceOf(BusinessException.class);
    }
}
