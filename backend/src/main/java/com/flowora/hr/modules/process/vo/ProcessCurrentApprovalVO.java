package com.flowora.hr.modules.process.vo;

import java.util.List;

public record ProcessCurrentApprovalVO(
        String mode,
        List<ProcessApprovalActorVO> approvers
) {
    public ProcessCurrentApprovalVO {
        approvers = approvers == null ? List.of() : List.copyOf(approvers);
    }
}
