package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.model.TokenPayload;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceImplTests {
    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    @Test
    void createsAndParsesRequiredClaims() {
        JwtServiceImpl service = new JwtServiceImpl(SECRET, 7200);
        SysUser user = new SysUser();
        user.setId(9007199254740993L);
        user.setEmployeeId(9007199254740995L);
        user.setEmployeeNo("202601005");
        user.setTokenVersion(3);

        String token = service.createAccessToken(user);
        TokenPayload payload = service.parseAccessToken(token);

        assertThat(payload.userId()).isEqualTo(user.getId());
        assertThat(payload.employeeId()).isEqualTo(user.getEmployeeId());
        assertThat(payload.employeeNo()).isEqualTo("202601005");
        assertThat(payload.tokenVersion()).isEqualTo(3);
        assertThat(payload.jti()).isNotBlank();
    }

    @Test
    void rejectsShortSecret() {
        assertThatThrownBy(() -> new JwtServiceImpl("too-short", 7200))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
