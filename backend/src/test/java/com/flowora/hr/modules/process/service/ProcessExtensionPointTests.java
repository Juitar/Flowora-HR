package com.flowora.hr.modules.process.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.definition.ProcessDefinitionRegistry;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import com.flowora.hr.modules.process.port.ApprovalActorResolver;
import com.flowora.hr.modules.process.routing.ProcessRoutingService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProcessExtensionPointTests {
    private final ProcessDefinitionRegistry definitions = new ProcessDefinitionRegistry();

    @Test
    void publishesEightConfirmedDefinitionsWithoutEnablingMissingResolvers() {
        ApprovalActorResolver directManager = mock(ApprovalActorResolver.class);
        when(directManager.supports(ApproverSource.DIRECT_MANAGER)).thenReturn(true);
        ProcessRoutingService routing = new ProcessRoutingService(List.of(directManager));

        assertThat(definitions.all()).hasSize(8);
        routing.ensureRouteAvailable(definitions.require("ATTENDANCE_CORRECTION"));
        assertThatThrownBy(() -> routing.ensureRouteAvailable(definitions.require("LONG_LEAVE")))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo(ProcessErrorCode.PROCESS_TYPE_UNAVAILABLE));
    }

    @Test
    void callbackRequiredTypeStaysUnavailableUntilOwningModuleRegistersAdapter() {
        ProcessBusinessCallbackRegistry callbacks = new ProcessBusinessCallbackRegistry(List.of());

        callbacks.ensureAvailable(definitions.require("ATTENDANCE_CORRECTION"));
        assertThatThrownBy(() -> callbacks.ensureAvailable(definitions.require("SHORT_LEAVE")))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo(ProcessErrorCode.PROCESS_TYPE_UNAVAILABLE));
    }

    @Test
    void rejectsApprovalActorWithoutEmployeeIdentityBeforePersistence() {
        ApprovalActorResolver resolver = mock(ApprovalActorResolver.class);
        ApprovalNodeDefinition node = definitions.require("ATTENDANCE_CORRECTION").nodes().getFirst();
        ProcessInstance instance = new ProcessInstance();
        instance.setApplicantUserId(10L);
        when(resolver.supports(ApproverSource.DIRECT_MANAGER)).thenReturn(true);
        when(resolver.resolve(instance, node))
                .thenReturn(new ApprovalActorResolver.ResolvedApprovalActor(20L, null, "缺少员工身份"));
        ProcessRoutingService routing = new ProcessRoutingService(List.of(resolver));

        assertThatThrownBy(() -> routing.resolve(instance, node))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo(ProcessErrorCode.APPROVER_NOT_FOUND));
    }
}
