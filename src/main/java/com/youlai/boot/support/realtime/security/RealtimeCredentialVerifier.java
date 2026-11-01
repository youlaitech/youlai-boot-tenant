package com.youlai.boot.support.realtime.security;

import com.youlai.boot.common.exception.TokenInvalidException;
import com.youlai.boot.framework.security.config.SecurityProperties;
import com.youlai.boot.framework.security.model.SecurityUserDetails;
import com.youlai.boot.framework.security.port.PermissionPort;
import com.youlai.boot.framework.security.token.TokenManager;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.util.PatternMatchUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;

/**
 * 实时连接与 HTTP 请求共用会话校验，权限以服务端记录为准
 *
 * @author Ray.Hao
 * @since 4.13.0
 */
@Component
@RequiredArgsConstructor
public class RealtimeCredentialVerifier {
    private final TokenManager tokenManager;
    private final PermissionPort permissions;
    private final SecurityProperties securityProperties;

    /**
     * 复用登录令牌解析并提取实时连接所需权限
     */
    public VerifiedIdentity verify(String accessToken) {
        Authentication authentication;
        try {
            authentication = tokenManager.parseToken(accessToken);
        } catch (TokenInvalidException exception) {
            // 统一转成安全框架异常，接口层据此返回 401
            throw new BadCredentialsException("Invalid access token", exception);
        }
        if (authentication == null || !(authentication.getPrincipal() instanceof SecurityUserDetails details)) {
            throw new BadCredentialsException("Invalid access token");
        }
        Set<String> roles = details.getRoleCodes() == null ? Set.of() : details.getRoleCodes();
        Set<String> perms = roles.isEmpty() ? Set.of() : permissions.getRolePerms(roles);
        boolean presenceAllowed = roles.contains("ROOT") || perms.stream()
                .anyMatch(perm -> PatternMatchUtils.simpleMatch(perm, "sys:online:view"));
        return new VerifiedIdentity(details.getUserId(), presenceAllowed, resolveExpiresAt());
    }

    /**
     * 令牌解析结果不含到期时间，按会话配置的有效期计算
     */
    private Instant resolveExpiresAt() {
        Duration ttl = securityProperties.getToken() == null
                ? null : securityProperties.getToken().getAccessTokenTimeToLive();
        long seconds = ttl == null || ttl.isZero() || ttl.isNegative() ? 3600 : ttl.toSeconds();
        return Instant.now().plusSeconds(seconds);
    }

    /**
     * 已验证的用户身份、凭证期限及在线统计权限
     */
    public record VerifiedIdentity(Long userId, boolean presenceAllowed, Instant credentialExpiresAt) {
    }
}
