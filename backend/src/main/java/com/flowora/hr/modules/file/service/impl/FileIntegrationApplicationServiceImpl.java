package com.flowora.hr.modules.file.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.modules.file.dto.BindAttachmentsCommand;
import com.flowora.hr.modules.file.dto.StoreGeneratedFileCommand;
import com.flowora.hr.modules.file.entity.FileAttachment;
import com.flowora.hr.modules.file.mapper.FileAttachmentMapper;
import com.flowora.hr.modules.file.service.FileIntegrationApplicationService;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class FileIntegrationApplicationServiceImpl implements FileIntegrationApplicationService {
    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "png", "jpg", "jpeg", "doc", "docx", "xls", "xlsx", "zip", "csv");

    private final MinioClient minio;
    private final FileAttachmentMapper mapper;
    private final String bucket;

    public FileIntegrationApplicationServiceImpl(MinioClient minio, FileAttachmentMapper mapper,
                                                 @Value("${minio.bucket}") String bucket) {
        this.minio = minio;
        this.mapper = mapper;
        this.bucket = bucket;
    }

    @Override
    @Transactional
    public void bindAttachments(BindAttachmentsCommand command) {
        validateBind(command);
        for (Long attachmentId : command.attachmentIds().stream().distinct().toList()) {
            FileAttachment attachment = required(attachmentId);
            if (Objects.equals(attachment.getBusinessType(), command.businessType())
                    && Objects.equals(attachment.getBusinessId(), command.businessId())) {
                continue;
            }
            if (attachment.getBusinessType() != null || attachment.getBusinessId() != null) {
                throw new BusinessException(ErrorCodes.CONFLICT, "附件已绑定到其他业务资源");
            }
            attachment.setBusinessType(command.businessType());
            attachment.setBusinessId(command.businessId());
            if (mapper.updateById(attachment) != 1) {
                throw new BusinessException(ErrorCodes.CONFLICT, "附件绑定状态已变化，请重试");
            }
        }
    }

    @Override
    @Transactional
    public Long storeGeneratedFile(StoreGeneratedFileCommand command) {
        validateGenerated(command);
        String hash = sha256(command.content());
        FileAttachment existing = mapper.selectOne(new LambdaQueryWrapper<FileAttachment>()
                .eq(FileAttachment::getRequestId, command.requestId())
                .eq(FileAttachment::getUploadUserId, command.operatorId()));
        if (existing != null) {
            if (!Objects.equals(existing.getFileHash(), hash)
                    || !Objects.equals(existing.getBusinessType(), command.businessType())
                    || !Objects.equals(existing.getBusinessId(), command.businessId())) {
                throw new BusinessException(ErrorCodes.CONFLICT, "requestId 已用于其他生成文件");
            }
            return existing.getId();
        }

        String originalName = baseName(command.fileName());
        String extension = extension(originalName);
        String objectKey = "generated/" + LocalDate.now().toString().replace("-", "/")
                + "/" + UUID.randomUUID() + "." + extension;
        try (ByteArrayInputStream input = new ByteArrayInputStream(command.content())) {
            minio.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(input, command.content().length, -1)
                    .contentType(command.contentType())
                    .build());
            FileAttachment attachment = new FileAttachment();
            attachment.setRequestId(command.requestId());
            attachment.setOriginalName(originalName);
            attachment.setFileExt(extension);
            attachment.setContentType(command.contentType());
            attachment.setFileSize((long) command.content().length);
            attachment.setBucketName(bucket);
            attachment.setObjectKey(objectKey);
            attachment.setFileHash(hash);
            attachment.setBusinessType(command.businessType());
            attachment.setBusinessId(command.businessId());
            attachment.setUploadUserId(command.operatorId());
            attachment.setVisibility("PRIVATE");
            attachment.setFileStatus("AVAILABLE");
            attachment.setIsDeleted(0);
            if (mapper.insert(attachment) != 1 || attachment.getId() == null) {
                throw new BusinessException(ErrorCodes.CONFLICT, "生成文件元数据写入失败");
            }
            return attachment.getId();
        } catch (BusinessException exception) {
            removeQuietly(objectKey);
            throw exception;
        } catch (Exception exception) {
            removeQuietly(objectKey);
            throw new BusinessException(2_00_500, "生成文件存储失败");
        }
    }

    private void validateBind(BindAttachmentsCommand command) {
        Collection<Long> ids = command == null ? null : command.attachmentIds();
        if (command == null || ids == null || ids.stream().anyMatch(Objects::isNull)
                || blank(command.businessType()) || command.businessId() == null
                || blank(command.requestId()) || command.requestId().length() > 64) {
            throw new BusinessException(ErrorCodes.INVALID_REQUEST, "附件绑定命令不完整");
        }
    }

    private void validateGenerated(StoreGeneratedFileCommand command) {
        if (command == null || blank(command.fileName()) || blank(command.contentType())
                || command.content() == null || command.content().length == 0
                || command.content().length > MAX_FILE_SIZE || blank(command.businessType())
                || command.businessId() == null || command.operatorId() == null
                || blank(command.requestId()) || command.requestId().length() > 64
                || !ALLOWED_EXTENSIONS.contains(extension(baseName(command.fileName())))) {
            throw new BusinessException(ErrorCodes.INVALID_REQUEST, "生成文件命令不合法");
        }
    }

    private FileAttachment required(Long id) {
        FileAttachment attachment = mapper.selectById(id);
        if (attachment == null || Integer.valueOf(1).equals(attachment.getIsDeleted())
                || !"AVAILABLE".equals(attachment.getFileStatus())) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "附件不存在或不可用");
        }
        return attachment;
    }

    private String baseName(String fileName) {
        String normalized = fileName.trim().replace('\\', '/');
        return normalized.substring(normalized.lastIndexOf('/') + 1);
    }

    private String extension(String fileName) {
        int separator = fileName.lastIndexOf('.');
        return separator < 0 ? "" : fileName.substring(separator + 1).toLowerCase();
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 不可用", exception);
        }
    }

    private void removeQuietly(String objectKey) {
        try {
            minio.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(objectKey).build());
        } catch (Exception ignored) {
            // Object cleanup is retried by storage operations monitoring.
        }
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
