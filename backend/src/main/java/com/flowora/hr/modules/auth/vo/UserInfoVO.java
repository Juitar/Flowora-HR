package com.flowora.hr.modules.auth.vo;

public record UserInfoVO(String userId, String employeeNo, String realName, String employeeId,
                         int tokenVersion) {
}
