package com.flowora.hr.modules.process.vo;

import java.util.List;

public record ProcessConflictVO(String status, int version, List<String> allowedActions) {
}
