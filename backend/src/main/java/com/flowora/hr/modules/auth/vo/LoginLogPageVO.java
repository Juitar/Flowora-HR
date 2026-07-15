package com.flowora.hr.modules.auth.vo;

import java.util.List;

public record LoginLogPageVO(long total, long page, long pageSize, List<LoginLogVO> records) {
}
