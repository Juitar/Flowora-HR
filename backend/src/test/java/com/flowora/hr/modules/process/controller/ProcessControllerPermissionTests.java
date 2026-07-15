package com.flowora.hr.modules.process.controller;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessControllerPermissionTests {
    @Test
    void usesDedicatedPermissionsForProcessInstanceActions() throws Exception {
        assertThat(java.util.Arrays.stream(ProcessController.class.getDeclaredMethods())
                .map(java.lang.reflect.Method::getName)).doesNotContain("start");
        assertPermission("myInstances", "hasAuthority('process:instance:view')");
        assertPermission("detail", "hasAuthority('process:instance:view')");
        assertPermission("cancel", "hasAuthority('process:instance:cancel')");
    }

    private void assertPermission(String methodName, String expression) {
        PreAuthorize annotation = java.util.Arrays.stream(ProcessController.class.getDeclaredMethods())
                .filter(method -> method.getName().equals(methodName))
                .findFirst()
                .orElseThrow()
                .getAnnotation(PreAuthorize.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo(expression);
    }
}
