package com.flowora.hr.modules.organization.integration;

import java.util.Set;

public record ResolvedDataScope(boolean all, boolean self, Set<Long> departmentIds) {
}
