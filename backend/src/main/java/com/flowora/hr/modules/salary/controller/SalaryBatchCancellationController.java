package com.flowora.hr.modules.salary.controller;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.salary.dto.CancelSalaryBatchCommand;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.integration.SalaryCurrentUserGateway;
import com.flowora.hr.modules.salary.service.SalaryBatchCancellationService;
import com.flowora.hr.modules.salary.vo.SalaryBatchCancellationView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/salary/batches")
public class SalaryBatchCancellationController {
    private final SalaryBatchCancellationService cancellationService;
    private final ObjectProvider<SalaryCurrentUserGateway> currentUserProvider;

    public SalaryBatchCancellationController(SalaryBatchCancellationService cancellationService,
                                             ObjectProvider<SalaryCurrentUserGateway> currentUserProvider) {
        this.cancellationService = cancellationService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('salary:batch:create')")
    public Result<SalaryBatchCancellationView> cancel(@PathVariable Long id,
                                                       @Valid @RequestBody CancelRequest request) {
        SalaryCurrentUserGateway current = current();
        if (!current.canAccessBatch("salary:batch:create", id)) {
            throw new BusinessException(2_08_005, "无权访问该薪资批次");
        }
        SalaryBatch batch = cancellationService.cancel(new CancelSalaryBatchCommand(id, request.version(),
                request.reason(), request.requestId(), current.currentUserId()));
        return Result.success(new SalaryBatchCancellationView(batch.getId(), batch.getStatus(),
                batch.getCanceledTime(), batch.getCancelOperatorId(), batch.getCancelReason(), batch.getVersion()));
    }

    private SalaryCurrentUserGateway current() {
        SalaryCurrentUserGateway gateway = currentUserProvider.getIfAvailable();
        if (gateway == null) throw new BusinessException(2_01_001, "当前用户上下文尚未装配");
        return gateway;
    }

    public record CancelRequest(@NotNull Integer version,
                                @NotBlank @Size(max = 500) String reason,
                                @NotBlank @Size(max = 64) String requestId) {
    }
}
