package com.flowora.hr.modules.permission.bootstrap;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.auth.dto.BootstrapAccount;
import com.flowora.hr.modules.auth.service.AccountAuthorizationService;
import com.flowora.hr.modules.auth.service.BootstrapAccountService;
import com.flowora.hr.modules.permission.entity.SysRole;
import com.flowora.hr.modules.permission.entity.SysUserRole;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import com.flowora.hr.modules.permission.mapper.SysUserRoleMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

@Component
@ConditionalOnProperty(prefix = "auth.bootstrap-admin", name = "enabled", havingValue = "true")
public class BootstrapAdminInitializer implements ApplicationRunner {
    private static final Pattern STRONG_PASSWORD =
            Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,128}$");

    private final BootstrapAccountService bootstrapAccounts;
    private final AccountAuthorizationService accountAuthorizations;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final String employeeNo;
    private final String realName;
    private final String password;

    public BootstrapAdminInitializer(BootstrapAccountService bootstrapAccounts,
                                     AccountAuthorizationService accountAuthorizations,
                                     SysRoleMapper roleMapper,
                                     SysUserRoleMapper userRoleMapper,
                                     @Value("${auth.bootstrap-admin.employee-no:admin}") String employeeNo,
                                     @Value("${auth.bootstrap-admin.real-name:系统管理员}") String realName,
                                     @Value("${auth.bootstrap-admin.password:}") String password) {
        this.bootstrapAccounts = bootstrapAccounts;
        this.accountAuthorizations = accountAuthorizations;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.employeeNo = employeeNo.trim();
        this.realName = realName.trim();
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        validateConfiguration();
        SysRole adminRole = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, "SYSTEM_ADMIN")
                .eq(SysRole::getStatus, true)
                .eq(SysRole::getIsDeleted, false));
        if (adminRole == null) {
            throw new IllegalStateException("SYSTEM_ADMIN role is not initialized; verify Flyway migration status");
        }
        BootstrapAccount account = bootstrapAccounts.ensureAccount(employeeNo, realName, password);
        long exists = userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, account.userId())
                .eq(SysUserRole::getRoleId, adminRole.getId())
                .eq(SysUserRole::getIsDeleted, false));
        if (exists == 0) {
            SysUserRole binding = new SysUserRole();
            binding.setUserId(account.userId());
            binding.setRoleId(adminRole.getId());
            binding.setIsDeleted(false);
            userRoleMapper.insert(binding);
            accountAuthorizations.invalidateUserSession(account.userId());
        }
    }

    private void validateConfiguration() {
        if (employeeNo.isBlank() || employeeNo.length() > 32) {
            throw new IllegalStateException("AUTH_BOOTSTRAP_ADMIN_EMPLOYEE_NO must contain 1-32 characters");
        }
        if (realName.isBlank() || realName.length() > 64) {
            throw new IllegalStateException("AUTH_BOOTSTRAP_ADMIN_REAL_NAME must contain 1-64 characters");
        }
        if (!STRONG_PASSWORD.matcher(password).matches()) {
            throw new IllegalStateException(
                    "AUTH_BOOTSTRAP_ADMIN_PASSWORD must be 8-128 characters and include uppercase, lowercase and digit");
        }
    }
}
