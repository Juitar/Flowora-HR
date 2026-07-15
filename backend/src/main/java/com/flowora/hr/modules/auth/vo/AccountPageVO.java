package com.flowora.hr.modules.auth.vo;

import java.util.List;

public record AccountPageVO(long total, long page, long pageSize, List<AccountVO> records) {
}
