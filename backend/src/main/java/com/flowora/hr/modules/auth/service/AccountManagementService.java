package com.flowora.hr.modules.auth.service;

import com.flowora.hr.modules.auth.dto.ResetPasswordRequest;
import com.flowora.hr.modules.auth.vo.AccountStatusVO;
import com.flowora.hr.modules.auth.vo.AccountPageVO;

public interface AccountManagementService {
    AccountPageVO list(long page, long pageSize, String status, String keyword);
    AccountStatusVO resetPassword(Long userId, ResetPasswordRequest request);
    AccountStatusVO disable(Long userId, Long operatorId);
    AccountStatusVO enable(Long userId);
    AccountStatusVO unlock(Long userId);
}
