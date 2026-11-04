package com.youlai.boot.framework.web.filter;

import com.youlai.boot.common.constant.SecurityConstants;
import com.youlai.boot.framework.security.model.SecurityUserDetails;
import com.youlai.boot.framework.security.session.SessionService;
import com.youlai.boot.framework.tenant.TenantContextHolder;
import com.youlai.boot.framework.tenant.TenantDomainResolver;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 租户上下文过滤器
 *
 * @author Ray.Hao
 * @since 3.0.0
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class TenantContextFilter extends OncePerRequestFilter {

    private final SessionService sessionService;
    private final TenantDomainResolver tenantDomainResolver;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            Long tenantId = resolveTenantId(request);
            if (tenantId != null) {
                TenantContextHolder.setTenantId(tenantId);
            }
            filterChain.doFilter(request, response);
        } finally {
            TenantContextHolder.clear();
        }
    }

    /**
     * 按会话身份、访问凭证、域名的顺序确定租户
     */
    private Long resolveTenantId(HttpServletRequest request) {
        Long tenantId = tenantFromPrincipal();
        if (tenantId == null) {
            tenantId = tenantFromAccessToken(request);
        }
        if (tenantId == null) {
            String domain = request.getServerName();
            if (StringUtils.hasText(domain)) {
                tenantId = tenantDomainResolver.getTenantIdByDomain(domain);
            }
        }
        return tenantId;
    }

    private Long tenantFromPrincipal() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof SecurityUserDetails details
                ? details.getTenantId() : null;
    }

    /**
     * 过滤器早于安全链执行，此时只能从会话反查租户
     */
    private Long tenantFromAccessToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith(SecurityConstants.BEARER_TOKEN_PREFIX)) {
            return null;
        }
        String token = authHeader.substring(SecurityConstants.BEARER_TOKEN_PREFIX.length());
        try {
            return sessionService.authenticate(token).principal().tenantId();
        } catch (Exception e) {
            log.warn("TenantContextFilter session lookup failed: {}", e.getMessage());
            return null;
        }
    }
}
