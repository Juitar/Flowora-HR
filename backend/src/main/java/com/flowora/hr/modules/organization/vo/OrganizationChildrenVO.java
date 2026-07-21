package com.flowora.hr.modules.organization.vo;

import java.util.List;

public record OrganizationChildrenVO(
        List<OrganizationNodeVO> records,
        String nextCursor,
        boolean hasMore,
        String dataVersion
) {
}
