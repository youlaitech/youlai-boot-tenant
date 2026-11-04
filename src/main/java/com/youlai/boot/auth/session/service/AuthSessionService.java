package com.youlai.boot.auth.session.service;

import com.youlai.boot.common.exception.BusinessException;
import com.youlai.boot.common.result.ResultCode;
import com.youlai.boot.framework.security.model.SecurityUserDetails;
import com.youlai.boot.framework.security.model.TokenPair;
import com.youlai.boot.framework.security.session.AuthenticatedSession;
import com.youlai.boot.framework.security.session.SessionService;
import com.youlai.boot.framework.tenant.TenantContextHolder;
import com.youlai.boot.system.service.TenantService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * 登录态服务
 *
 * @author Ray.Hao
 * @since 4.8.0
 */
@Service
@RequiredArgsConstructor
public class AuthSessionService {

    private final SessionService sessions;
    private final TenantService tenantService;

    public void logout() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getDetails() instanceof AuthenticatedSession session)) {
            return;
        }
        sessions.revokeSession(session.id());
        SecurityContextHolder.clearContext();
    }

    public TokenPair refreshToken(String refreshToken) {
        return sessions.refresh(refreshToken);
    }

    /**
     * 切换租户
     *
     * @param tenantId 目标租户ID
     * @return 目标租户下的访问令牌
     */
    public TokenPair switchTenant(Long tenantId) {
        if (!tenantService.hasTenantSwitchPermission()) {
            throw new BusinessException("无权限");
        }

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof SecurityUserDetails details)) {
            throw new BusinessException(ResultCode.ACCESS_TOKEN_INVALID);
        }
        if (!tenantService.canAccessTenant(details.getUserId(), tenantId)) {
            throw new BusinessException("无权限");
        }

        // 会话只读取身份与租户，角色和权限在创建时按目标租户重新装载
        var target = new SecurityUserDetails();
        target.setUserId(details.getUserId());
        target.setTenantId(tenantId);
        var targetAuthentication = UsernamePasswordAuthenticationToken.authenticated(
                target, null, details.getAuthorities());

        Long previousTenant = TenantContextHolder.getTenantId();
        TenantContextHolder.setTenantId(tenantId);
        try {
            return sessions.create(targetAuthentication);
        } finally {
            restoreTenant(previousTenant);
        }
    }

    /**
     * 恢复切换前的租户上下文
     */
    private static void restoreTenant(Long tenantId) {
        if (tenantId == null) {
            TenantContextHolder.remove();
        } else {
            TenantContextHolder.setTenantId(tenantId);
        }
    }

}
