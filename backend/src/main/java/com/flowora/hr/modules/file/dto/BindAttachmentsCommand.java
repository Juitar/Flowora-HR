package com.flowora.hr.modules.file.dto;

import java.util.Collection;

public record BindAttachmentsCommand(Collection<Long> attachmentIds, String businessType,
                                     Long businessId, String requestId) {
}
