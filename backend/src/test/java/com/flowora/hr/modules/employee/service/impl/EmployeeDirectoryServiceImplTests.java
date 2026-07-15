package com.flowora.hr.modules.employee.service.impl;

import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.employee.mapper.EmployeeDirectoryMapper;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class EmployeeDirectoryServiceImplTests {
    private final EmployeeDirectoryMapper directoryMapper = mock(EmployeeDirectoryMapper.class);
    private final UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
    private final EmployeeDirectoryServiceImpl service =
            new EmployeeDirectoryServiceImpl(directoryMapper, identities);

    @Test
    void resolvesManagerRelationshipAndAccountThroughSeparateModuleContracts() {
        when(directoryMapper.selectDirectManagerEmployeeId(100L)).thenReturn(200L);
        when(identities.findActiveByEmployeeId(200L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(20L, 200L, "直属上级")));

        var candidate = service.resolveDirectManager(100L);

        assertThat(candidate).isNotNull();
        assertThat(candidate.userId()).isEqualTo(20L);
        assertThat(candidate.employeeId()).isEqualTo(200L);
        assertThat(candidate.displayName()).isEqualTo("直属上级");
    }

    @Test
    void returnsNoCandidateWhenEmployeeHasNoManagerRelationship() {
        when(directoryMapper.selectDirectManagerEmployeeId(100L)).thenReturn(null);

        assertThat(service.resolveDirectManager(100L)).isNull();
        verifyNoInteractions(identities);
    }

    @Test
    void ignoresNullEmployeeWithoutAccessingEitherModule() {
        assertThat(service.resolveDirectManager(null)).isNull();
        verifyNoInteractions(directoryMapper, identities);
    }
}
