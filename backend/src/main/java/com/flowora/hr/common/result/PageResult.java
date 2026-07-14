package com.flowora.hr.common.result;

import java.util.List;

public record PageResult<T>(long total, long page, long pageSize, List<T> records) {
}
