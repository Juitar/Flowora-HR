package com.flowora.hr.modules.file.controller;

import com.flowora.hr.modules.file.entity.FileAttachment;

public record FileAttachmentView(Long id, String requestId, String originalName, String fileExt, String contentType, Long fileSize, String businessType, Long businessId, String visibility, String fileStatus) {
    public static FileAttachmentView from(FileAttachment v) { return new FileAttachmentView(v.getId(),v.getRequestId(),v.getOriginalName(),v.getFileExt(),v.getContentType(),v.getFileSize(),v.getBusinessType(),v.getBusinessId(),v.getVisibility(),v.getFileStatus()); }
}
