package com.flowora.hr.modules.auth.vo;

import java.time.LocalDateTime;

public record LoginLogVO(String id, String loginIp, String userAgent, String loginResult,
                         String failReason, LocalDateTime loginTime) {
}
