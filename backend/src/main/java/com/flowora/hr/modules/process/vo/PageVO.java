package com.flowora.hr.modules.process.vo;

import java.util.List;

public record PageVO<T>(long total, long page, long pageSize, List<T> records) {
}
