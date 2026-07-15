package com.flowora.hr.modules.auth.mapper;

import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;

class AuthMapperAnnotationTests {
    @Test
    void accountQueryScriptsCanBeParsedByMyBatis() {
        assertThatCode(() -> new Configuration().addMapper(SysUserMapper.class))
                .doesNotThrowAnyException();
    }
}
