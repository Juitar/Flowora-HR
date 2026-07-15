package com.flowora.hr.modules.auth.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.auth.dto.ResetPasswordRequest;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.service.AccountManagementService;
import com.flowora.hr.modules.auth.vo.AccountStatusVO;
import com.flowora.hr.modules.auth.vo.AccountPageVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sys/users")
@PreAuthorize("hasAuthority('sys:user:account')")
public class AccountManagementController {
    private final AccountManagementService accountManagementService;

    public AccountManagementController(AccountManagementService accountManagementService) {
        this.accountManagementService = accountManagementService;
    }

    @GetMapping
    public Result<AccountPageVO> list(@RequestParam(defaultValue = "1") long page,
                                      @RequestParam(defaultValue = "20") long pageSize,
                                      @RequestParam(required = false) String status,
                                      @RequestParam(required = false) String keyword) {
        return Result.success(accountManagementService.list(page, pageSize, status, keyword));
    }

    @PutMapping("/{id}/password")
    public Result<AccountStatusVO> resetPassword(@PathVariable Long id,
                                                  @Valid @RequestBody ResetPasswordRequest request) {
        return Result.success(accountManagementService.resetPassword(id, request));
    }

    @PostMapping("/{id}/disable")
    public Result<AccountStatusVO> disable(@PathVariable Long id,
                                            @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(accountManagementService.disable(id, principal.userId()));
    }

    @PostMapping("/{id}/enable")
    public Result<AccountStatusVO> enable(@PathVariable Long id) {
        return Result.success(accountManagementService.enable(id));
    }

    @PostMapping("/{id}/unlock")
    public Result<AccountStatusVO> unlock(@PathVariable Long id) {
        return Result.success(accountManagementService.unlock(id));
    }
}
