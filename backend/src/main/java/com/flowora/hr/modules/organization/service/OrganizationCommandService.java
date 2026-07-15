package com.flowora.hr.modules.organization.service;

import com.flowora.hr.modules.organization.dto.MergeDepartmentPreviewRequest;
import com.flowora.hr.modules.organization.dto.MergeDepartmentRequest;
import com.flowora.hr.modules.organization.dto.UpdateNodeOrderRequest;
import com.flowora.hr.modules.organization.vo.MergePreviewVO;
import com.flowora.hr.modules.organization.vo.MergeResultVO;

public interface OrganizationCommandService {
    void updateOrder(Long parentNodeId, UpdateNodeOrderRequest request);

    MergePreviewVO previewMerge(MergeDepartmentPreviewRequest request);

    MergeResultVO merge(MergeDepartmentRequest request);
}
