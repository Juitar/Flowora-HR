package com.flowora.hr.modules.file.dto;

public record StoreGeneratedFileCommand(String fileName, String contentType, byte[] content,
                                        String businessType, Long businessId, Long operatorId,
                                        String requestId) {
}
