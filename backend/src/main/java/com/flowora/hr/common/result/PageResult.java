package com.flowora.hr.common.result;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class PageResult<T> {
    private long total;
    private long page;
    private long pageSize;
    private List<T> records;
}
