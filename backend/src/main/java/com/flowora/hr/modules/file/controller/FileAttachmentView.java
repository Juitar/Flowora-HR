package com.flowora.hr.modules.file.controller;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.flowora.hr.modules.file.entity.FileAttachment;

public record FileAttachmentView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                                 String requestId, String originalName, String fileExt, String contentType,
                                 Long fileSize, String businessType,
                                 @JsonSerialize(using = ToStringSerializer.class) Long businessId,
                                 String visibility, String fileStatus) {
    public static FileAttachmentView from(FileAttachment v) { return new FileAttachmentView(v.getId(),v.getRequestId(),v.getOriginalName(),v.getFileExt(),v.getContentType(),v.getFileSize(),v.getBusinessType(),v.getBusinessId(),v.getVisibility(),v.getFileStatus()); }
}
