package com.flowora.hr.modules.organization.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.util.List;

public record OrganizationSearchResultVO(
        @JsonSerialize(using = ToStringSerializer.class) Long nodeId,
        String nodeType,
        @JsonSerialize(using = ToStringSerializer.class) Long businessId,
        @JsonSerialize(using = ToStringSerializer.class) Long parentNodeId,
        String name,
        String employeeNo,
        String positionName,
        @JsonSerialize(contentUsing = ToStringSerializer.class) List<Long> ancestorNodeIds
) {
}
