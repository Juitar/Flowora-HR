package com.flowora.hr.modules.transfer.vo;

import java.util.List;
import java.util.Map;

public record TransferDetailVO(
        TransferListItemVO process,
        Map<String, Object> form,
        List<ApprovalTimelineItem> timeline,
        List<String> allowedActions
) {
}
