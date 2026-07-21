package com.flowora.hr.modules.file;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.security.BusinessResourceAuthorization;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.file.entity.FileAttachment;
import com.flowora.hr.modules.file.mapper.FileAttachmentMapper;
import com.flowora.hr.modules.file.service.FileCleanupManagedJob;
import com.flowora.hr.modules.file.service.impl.FileAttachmentApplicationServiceImpl;
import com.flowora.hr.modules.system.service.AuditService;
import io.minio.MinioClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class FileAttachmentApplicationServiceImplTests {
    private final MinioClient minio = mock(MinioClient.class);
    private final FileAttachmentMapper attachments = mock(FileAttachmentMapper.class);
    private final CurrentUserProvider users = mock(CurrentUserProvider.class);
    private final BusinessResourceAuthorization authorization = mock(BusinessResourceAuthorization.class);
    private final AuditService audit = mock(AuditService.class);
    private FileAttachmentApplicationServiceImpl service;

    @BeforeEach
    void setUp() {
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 100L, "employee-10", Set.of()));
        when(authorization.canAccess(any(), any(), any(), anyString())).thenReturn(true);
        service = new FileAttachmentApplicationServiceImpl(minio, attachments, users, authorization, audit);
        ReflectionTestUtils.setField(service, "bucket", "flowora-test");
    }

    @Test
    void returnsExistingAttachmentForTheSameUploadRequestWithoutUploadingAgain() {
        FileAttachment existing = attachment(1L, 10L, "AVAILABLE");
        when(attachments.selectOne(any())).thenReturn(existing);

        FileAttachment result = service.upload("request-1", validFile(), "LEAVE_PROOF", 5L, "PRIVATE");

        assertSame(existing, result);
        verifyNoInteractions(minio);
        verify(attachments, never()).insert(any(FileAttachment.class));
    }

    @Test
    void rejectsUnsupportedFileTypesBeforeCallingObjectStorage() {
        MockMultipartFile executable = new MockMultipartFile("file", "unsafe.exe", "application/octet-stream", "binary".getBytes());

        assertThrows(BusinessException.class,
                () -> service.upload("request-invalid", executable, "LEAVE_PROOF", 5L, "PRIVATE"));

        verifyNoInteractions(minio, attachments);
    }

    @Test
    void compensatesObjectStorageWhenMetadataPersistenceFails() throws Exception {
        when(attachments.selectOne(any())).thenReturn(null);
        when(attachments.insert(any(FileAttachment.class))).thenThrow(new IllegalStateException("database unavailable"));

        assertThrows(BusinessException.class,
                () -> service.upload("request-2", validFile(), "LEAVE_PROOF", 5L, "PRIVATE"));

        verify(minio).putObject(any());
        verify(minio).removeObject(any());
    }

    @Test
    void deniesSignedUrlBeforeCallingObjectStorageWhenBusinessAuthorizationFails() {
        FileAttachment attachment = attachment(3L, 10L, "AVAILABLE");
        when(attachments.selectById(3L)).thenReturn(attachment);
        when(authorization.canAccess(any(), eq("LEAVE_PROOF"), eq(5L), eq("download"))).thenReturn(false);

        assertThrows(BusinessException.class, () -> service.signedUrl(3L, false));

        verifyNoInteractions(minio, audit);
    }

    @Test
    void deniesMetadataReadWhenBusinessAuthorizationFails() {
        FileAttachment attachment = attachment(6L, 10L, "AVAILABLE");
        when(attachments.selectById(6L)).thenReturn(attachment);
        when(authorization.canAccess(any(), eq("LEAVE_PROOF"), eq(5L), eq("view"))).thenReturn(false);

        assertThrows(BusinessException.class, () -> service.get(6L));
    }

    @Test
    void deniesUploaderBindingOrDeletingWhenBusinessAuthorizationFails() {
        FileAttachment attachment = attachment(7L, 10L, "AVAILABLE");
        attachment.setBusinessType(null);
        attachment.setBusinessId(null);
        when(attachments.selectById(7L)).thenReturn(attachment);
        when(authorization.canAccess(any(), eq("LEAVE_PROOF"), eq(5L), eq("bind"))).thenReturn(false);

        assertThrows(BusinessException.class, () -> service.bind(7L, "LEAVE_PROOF", 5L));
        when(authorization.canAccess(any(), eq("LEAVE_PROOF"), eq(5L), eq("delete"))).thenReturn(false);
        attachment.setBusinessType("LEAVE_PROOF");
        attachment.setBusinessId(5L);
        assertThrows(BusinessException.class, () -> service.delete(7L));
        verify(attachments, never()).updateById(any(FileAttachment.class));
    }

    @Test
    void deniesBusinessUploadBeforeCallingObjectStorageWhenAuthorizationFails() {
        when(authorization.canAccess(any(), eq("LEAVE_PROOF"), eq(5L), eq("bind"))).thenReturn(false);

        assertThrows(BusinessException.class,
                () -> service.upload("request-denied", validFile(), "LEAVE_PROOF", 5L, "PRIVATE"));

        verifyNoInteractions(minio, attachments);
    }

    @Test
    void allowsOnlyTheUploaderToReadAnUnboundAttachment() {
        FileAttachment attachment = attachment(8L, 10L, "AVAILABLE");
        attachment.setBusinessType(null);
        attachment.setBusinessId(null);
        when(attachments.selectById(8L)).thenReturn(attachment);

        assertSame(attachment, service.get(8L));
        verifyNoInteractions(authorization);

        when(users.currentUser()).thenReturn(new CurrentUser(11L, 101L, "employee-11", Set.of()));
        assertThrows(BusinessException.class, () -> service.get(8L));
    }

    @Test
    void refusesToBindAnotherUsersUnboundAttachment() {
        FileAttachment attachment = attachment(9L, 11L, "AVAILABLE");
        attachment.setBusinessType(null);
        attachment.setBusinessId(null);
        when(attachments.selectById(9L)).thenReturn(attachment);

        assertThrows(BusinessException.class, () -> service.bind(9L, "REPORT_EXPORT", 5L));

        verifyNoInteractions(authorization);
        verify(attachments, never()).updateById(any(FileAttachment.class));
    }

    @Test
    void rejectsPartialBusinessReferenceBeforeCallingObjectStorage() {
        assertThrows(BusinessException.class,
                () -> service.upload("request-invalid-reference", validFile(), "LEAVE_PROOF", null, "PRIVATE"));

        verifyNoInteractions(minio, attachments);
    }

    @Test
    void softDeletesBeforeTheScheduledObjectCleanup() {
        FileAttachment attachment = attachment(4L, 10L, "AVAILABLE");
        when(attachments.selectById(4L)).thenReturn(attachment);

        service.delete(4L);

        assertEquals("DELETED", attachment.getFileStatus());
        assertEquals(1, attachment.getIsDeleted());
        verify(attachments).updateById(attachment);
        verifyNoInteractions(minio);
    }

    @Test
    void cleanupJobPurgesDeletedObjectOnlyWhenItAcquiresTheDistributedLock() throws Exception {
        RedissonClient redisson = mock(RedissonClient.class);
        RLock lock = mock(RLock.class);
        FileAttachment attachment = attachment(5L, 10L, "DELETED");
        when(redisson.getLock("lock:job:file-cleanup")).thenReturn(lock);
        when(lock.tryLock()).thenReturn(true);
        when(attachments.selectList(any())).thenReturn(List.of(attachment));
        FileCleanupManagedJob job = new FileCleanupManagedJob(attachments, minio, redisson);

        job.execute();

        assertEquals("PURGED", attachment.getFileStatus());
        verify(minio).removeObject(any());
        verify(attachments).updateById(attachment);
        verify(lock).unlock();
    }

    private MockMultipartFile validFile() {
        return new MockMultipartFile("file", "leave-proof.pdf", "application/pdf", "file content".getBytes());
    }

    private FileAttachment attachment(Long id, Long uploader, String status) {
        FileAttachment value = new FileAttachment();
        value.setId(id); value.setUploadUserId(uploader); value.setBusinessType("LEAVE_PROOF"); value.setBusinessId(5L);
        value.setBucketName("flowora-test"); value.setObjectKey("business/test.pdf"); value.setFileStatus(status); value.setIsDeleted(0);
        return value;
    }
}
