package com.flowora.hr.modules.salary.controller;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.salary.dto.CreateSalaryBatchCommand;
import com.flowora.hr.modules.salary.dto.SalaryAccountCommand;
import com.flowora.hr.modules.salary.dto.SalaryAdjustmentCommand;
import com.flowora.hr.modules.salary.dto.SalaryCalculationCommand;
import com.flowora.hr.modules.salary.dto.SalaryItemCommand;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryAccount;
import com.flowora.hr.modules.salary.entity.SalaryItem;
import com.flowora.hr.modules.salary.entity.SalaryAdjustment;
import com.flowora.hr.modules.salary.vo.SalaryAccountView;
import com.flowora.hr.modules.salary.vo.SalaryItemView;
import com.flowora.hr.modules.salary.vo.SalaryAdjustmentView;
import com.flowora.hr.modules.salary.vo.SalaryBatchView;
import com.flowora.hr.modules.salary.integration.SalaryCurrentUserGateway;
import com.flowora.hr.modules.salary.service.SalaryAdjustmentService;
import com.flowora.hr.modules.salary.service.SalaryBatchApprovalService;
import com.flowora.hr.modules.salary.service.SalaryBatchLifecycleService;
import com.flowora.hr.modules.salary.service.SalaryBatchService;
import com.flowora.hr.modules.salary.service.SalaryCalculationService;
import com.flowora.hr.modules.salary.service.SalaryConfigurationService;
import com.flowora.hr.modules.salary.service.SalaryPayslipService;
import com.flowora.hr.modules.salary.service.SalaryQueryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import static com.flowora.hr.modules.salary.support.SalaryAccountScopeCodec.decode;

@RestController
@RequestMapping("/api/salary")
public class SalaryController {
    private final SalaryConfigurationService configurationService;
    private final SalaryBatchService batchService;
    private final SalaryCalculationService calculationService;
    private final SalaryAdjustmentService adjustmentService;
    private final SalaryBatchApprovalService approvalService;
    private final SalaryBatchLifecycleService lifecycleService;
    private final SalaryPayslipService payslipService;
    private final SalaryQueryService queryService;
    private final ObjectProvider<SalaryCurrentUserGateway> currentUserProvider;

    public SalaryController(SalaryConfigurationService configurationService, SalaryBatchService batchService,
                            SalaryCalculationService calculationService, SalaryAdjustmentService adjustmentService,
                            SalaryBatchApprovalService approvalService, SalaryBatchLifecycleService lifecycleService,
                            SalaryPayslipService payslipService, SalaryQueryService queryService,
                            ObjectProvider<SalaryCurrentUserGateway> currentUserProvider) {
        this.configurationService = configurationService;
        this.batchService = batchService;
        this.calculationService = calculationService;
        this.adjustmentService = adjustmentService;
        this.approvalService = approvalService;
        this.lifecycleService = lifecycleService;
        this.payslipService = payslipService;
        this.queryService = queryService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping("/accounts")
    @PreAuthorize("hasAuthority('salary:account:manage')")
    public Result<?> createAccount(@Valid @RequestBody SalaryAccountRequest input) {
        return Result.success(toView(configurationService.createAccount(accountCommand(input))));
    }

    @PutMapping("/accounts/{id}")
    @PreAuthorize("hasAuthority('salary:account:manage')")
    public Result<?> updateAccount(@PathVariable Long id, @Valid @RequestBody SalaryAccountRequest input) {
        return Result.success(toView(configurationService.updateAccount(id, accountCommand(input))));
    }

    @GetMapping("/accounts")
    @PreAuthorize("hasAuthority('salary:account:manage')")
    public Result<?> accounts(@RequestParam(defaultValue = "1") long page,
                              @RequestParam(defaultValue = "20") long size,
                              @RequestParam(required = false) String status,
                              @RequestParam(required = false) String keyword) {
        return Result.success(queryService.accounts(page, size, status, keyword));
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyAuthority('salary:batch:create','salary:batch:calculate','salary:payslip:publish')")
    public Result<?> overview(@RequestParam String month) {
        String permission = grantedPermission(
                "salary:batch:create", "salary:batch:calculate", "salary:payslip:publish");
        List<Long> employeeIds = current().resolveEmployeeScope(permission, List.of());
        return Result.success(queryService.overview(month, employeeIds));
    }

    @PostMapping("/items")
    @PreAuthorize("hasAuthority('salary:item:manage')")
    public Result<?> createItem(@Valid @RequestBody SalaryItemCommand command) {
        return Result.success(toView(configurationService.createItem(command)));
    }

    @PutMapping("/items/{id}")
    @PreAuthorize("hasAuthority('salary:item:manage')")
    public Result<?> updateItem(@PathVariable Long id, @Valid @RequestBody SalaryItemCommand command) {
        return Result.success(toView(configurationService.updateItem(id, command)));
    }

    @GetMapping("/items")
    @PreAuthorize("hasAuthority('salary:item:manage')")
    public Result<?> items(@RequestParam @Positive Long accountId,
                           @RequestParam(defaultValue = "1") long page,
                           @RequestParam(defaultValue = "20") long size,
                           @RequestParam(required = false) String status,
                           @RequestParam(required = false) String keyword) {
        return Result.success(queryService.items(accountId, page, size, status, keyword));
    }

    @PostMapping("/batches")
    @PreAuthorize("hasAuthority('salary:batch:create')")
    public Result<?> createBatch(@Valid @RequestBody CreateSalaryBatchRequest input) {
        List<Long> employeeIds = current().resolveEmployeeScope("salary:batch:create", input.employeeIds());
        if (employeeIds.size() != input.employeeIds().size()) throw forbidden();
        return Result.success(toView(batchService.create(new CreateSalaryBatchCommand(input.salaryMonth(), input.batchName(),
                input.businessCode(), input.employeeScope(), employeeIds, current().currentUserId(), input.requestId()))));
    }

    @GetMapping("/batches")
    @PreAuthorize("hasAnyAuthority('salary:batch:create','salary:batch:calculate','salary:batch:submit','salary:batch:audit')")
    public Result<?> batches(@RequestParam(defaultValue = "1") long page,
                             @RequestParam(defaultValue = "20") long size,
                             @RequestParam(required = false) String month,
                             @RequestParam(required = false) String status,
                             @RequestParam(required = false) List<Long> employeeIds) {
        String permission = grantedPermission("salary:batch:calculate", "salary:batch:submit",
                "salary:batch:audit", "salary:batch:create");
        List<Long> scope = current().resolveEmployeeScope(permission,
                employeeIds == null ? List.of() : employeeIds);
        return Result.success(queryService.batches(page, size, month, status, scope));
    }

    @PostMapping("/batches/{id}/calculate")
    @PreAuthorize("hasAuthority('salary:batch:calculate')")
    public Result<?> calculate(@PathVariable Long id, @Valid @RequestBody CalculateRequest request) {
        requireBatch("salary:batch:calculate", id);
        return Result.success(toView(calculationService.calculate(new SalaryCalculationCommand(id,
                current().currentUserId(), request.version(), "MANUAL", request.handlingRemark(), request.requestId()))));
    }

    @GetMapping("/batches/{id}/details")
    @PreAuthorize("hasAnyAuthority('salary:batch:calculate','salary:batch:submit','salary:batch:audit')")
    public Result<?> details(@PathVariable Long id) {
        requireBatch(grantedPermission("salary:batch:calculate", "salary:batch:submit", "salary:batch:audit"), id);
        return Result.success(queryService.batchDetails(id));
    }

    @GetMapping("/batches/{id}/calculation-attempts")
    @PreAuthorize("hasAuthority('salary:batch:calculate')")
    public Result<?> attempts(@PathVariable Long id) {
        requireBatch("salary:batch:calculate", id);
        return Result.success(queryService.batchDetails(id).attempts());
    }

    @PostMapping("/batches/{id}/adjustments")
    @PreAuthorize("hasAuthority('salary:batch:calculate')")
    public Result<?> addAdjustment(@PathVariable Long id, @Valid @RequestBody SalaryAdjustmentRequest input) {
        requireBatch("salary:batch:calculate", id);
        return Result.success(toView(adjustmentService.add(id, adjustmentCommand(input))));
    }

    @PutMapping("/batches/{id}/adjustments/{adjustmentId}")
    @PreAuthorize("hasAuthority('salary:batch:calculate')")
    public Result<?> updateAdjustment(@PathVariable Long id, @PathVariable Long adjustmentId,
                                      @Valid @RequestBody SalaryAdjustmentRequest input) {
        requireBatch("salary:batch:calculate", id);
        return Result.success(toView(adjustmentService.update(id, adjustmentId, adjustmentCommand(input))));
    }

    @DeleteMapping("/batches/{id}/adjustments/{adjustmentId}")
    @PreAuthorize("hasAuthority('salary:batch:calculate')")
    public Result<?> deleteAdjustment(@PathVariable Long id, @PathVariable Long adjustmentId,
                                      @RequestParam Integer version) {
        requireBatch("salary:batch:calculate", id);
        adjustmentService.delete(id, adjustmentId, version);
        return Result.success(null);
    }

    @PostMapping("/batches/{id}/submit")
    @PreAuthorize("hasAuthority('salary:batch:submit')")
    public Result<?> submit(@PathVariable Long id, @Valid @RequestBody VersionedRequest request) {
        requireBatch("salary:batch:submit", id);
        return Result.success(toView(approvalService.submit(id, current().currentUserId(), request.version(), request.requestId())));
    }

    @PostMapping("/batches/{id}/publish")
    @PreAuthorize("hasAuthority('salary:payslip:publish')")
    public Result<?> publish(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        requireBatch("salary:payslip:publish", id);
        return Result.success(toView(lifecycleService.publish(id, request.version(), LocalDateTime.now())));
    }

    @PostMapping("/batches/{id}/mark-paid")
    @PreAuthorize("hasAuthority('salary:payslip:publish')")
    public Result<?> markPaid(@PathVariable Long id, @Valid @RequestBody MarkPaidRequest request) {
        requireBatch("salary:payslip:publish", id);
        return Result.success(toView(lifecycleService.markPaid(id, request.paymentReference(), current().currentUserId(),
                request.version(), LocalDateTime.now())));
    }

    @PostMapping("/batches/{id}/archive")
    @PreAuthorize("hasAuthority('salary:payslip:publish')")
    public Result<?> archive(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        requireBatch("salary:payslip:publish", id);
        return Result.success(toView(lifecycleService.archive(id, request.version())));
    }

    @GetMapping("/payslips/me")
    @PreAuthorize("hasAuthority('salary:payslip:view')")
    public Result<?> myPayslips() {
        return Result.success(queryService.myPayslips(current().currentEmployeeId()));
    }

    @GetMapping("/payslips/{id}")
    @PreAuthorize("hasAuthority('salary:payslip:view')")
    public Result<?> payslip(@PathVariable Long id,
                             @RequestHeader(value = "X-Second-Factor-Ticket", required = false) String ticket) {
        SalaryCurrentUserGateway user = current();
        return Result.success(payslipService.viewMine(id, user.currentEmployeeId(), user.currentUserId(), ticket));
    }

    private SalaryAccountCommand accountCommand(SalaryAccountRequest input) {
        return new SalaryAccountCommand(input.accountName(), input.description(), input.scopeType(), input.scopeValues(),
                input.effectiveDate(), input.status(), current().currentUserId());
    }

    private SalaryAdjustmentCommand adjustmentCommand(SalaryAdjustmentRequest input) {
        return new SalaryAdjustmentCommand(input.employeeId(), input.salaryItemId(), input.afterAmount(),
                input.reason(), current().currentUserId(), input.version());
    }

    private SalaryCurrentUserGateway current() {
        SalaryCurrentUserGateway gateway = currentUserProvider.getIfAvailable();
        if (gateway == null) throw new BusinessException(2_01_001, "当前用户上下文尚未装配");
        return gateway;
    }

    private void requireBatch(String permission, Long batchId) {
        if (!current().canAccessBatch(permission, batchId)) throw forbidden();
    }

    private String grantedPermission(String... candidates) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null) {
            for (String candidate : candidates) {
                boolean granted = authentication.getAuthorities().stream()
                        .anyMatch(authority -> candidate.equals(authority.getAuthority()));
                if (granted) return candidate;
            }
        }
        throw forbidden();
    }

    private BusinessException forbidden() {
        return new BusinessException(2_08_005, "无权访问该薪资批次");
    }

    private SalaryAccountView toView(SalaryAccount item) {
        return new SalaryAccountView(item.getId(), item.getAccountName(), item.getDescription(), item.getScopeType(),
                decode(item.getScopeValues()), item.getEffectiveDate(), item.getStatus(), item.getCreateTime(), item.getUpdateTime());
    }

    private SalaryItemView toView(SalaryItem item) {
        return new SalaryItemView(item.getId(), item.getAccountId(), item.getItemCode(), item.getItemName(),
                item.getItemType(), item.getFormulaExpression(), item.getDefaultAmount(), item.getIsEditable(),
                item.getSortOrder(), item.getStatus());
    }

    private SalaryAdjustmentView toView(SalaryAdjustment item) {
        return new SalaryAdjustmentView(item.getId(), item.getBatchId(), item.getEmployeeId(), item.getItemCode(),
                item.getBeforeAmount(), item.getAfterAmount(), item.getReason(), item.getOperatorId(), item.getCreateTime());
    }

    private SalaryBatchView toView(SalaryBatch item) {
        return new SalaryBatchView(item.getId(), item.getSalaryMonth(), item.getBatchName(), item.getBusinessCode(),
                item.getEmployeeScope(), item.getStatus(), item.getTotalGrossSalary(), item.getTotalDeduction(),
                item.getTotalTax(), item.getTotalNetSalary(), item.getRetryCount(), item.getLastFailureType(),
                item.getLastFailureMessage(), item.getCalculateTime(), item.getSubmitTime(), item.getApproveTime(),
                item.getPublishTime(), item.getPaidTime(), item.getVersion());
    }

    public record CalculateRequest(@NotNull @PositiveOrZero Integer version,
                                   @Size(max = 500) String handlingRemark,
                                   @NotBlank @Size(max = 64) String requestId) { }
    public record VersionedRequest(@NotNull @PositiveOrZero Integer version,
                                   @NotBlank @Size(max = 64) String requestId) { }
    public record VersionRequest(@NotNull @PositiveOrZero Integer version) { }
    public record MarkPaidRequest(@NotNull @PositiveOrZero Integer version,
                                  @NotBlank @Size(max = 128) String paymentReference) { }
    public record SalaryAccountRequest(@NotBlank @Size(max = 100) String accountName,
                                       @Size(max = 500) String description,
                                       @NotBlank String scopeType,
                                       @NotEmpty List<@NotNull @Positive Long> scopeValues,
                                       @NotNull java.time.LocalDate effectiveDate,
                                       @NotBlank String status) { }
    public record CreateSalaryBatchRequest(
            @NotBlank @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String salaryMonth,
            @NotBlank @Size(max = 100) String batchName,
            @NotBlank @Size(max = 64) String businessCode,
            @NotBlank @Size(max = 500) String employeeScope,
            @NotEmpty List<@NotNull @Positive Long> employeeIds,
            @NotBlank @Size(max = 64) String requestId) { }
    public record SalaryAdjustmentRequest(@NotNull @Positive Long employeeId,
                                          @NotNull @Positive Long salaryItemId,
                                          @NotNull java.math.BigDecimal afterAmount,
                                          @NotBlank @Size(max = 500) String reason,
                                          @NotNull @PositiveOrZero Integer version) { }
}
