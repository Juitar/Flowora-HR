package com.flowora.hr.modules.organization.vo;

import java.util.List;

public record OrganizationTreeVO(List<OrganizationNodeVO> nodes, String dataVersion) {
}
