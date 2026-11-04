package com.youlai.boot.framework.security.util;

import com.youlai.boot.common.constant.SystemConstants;
import com.youlai.boot.framework.security.model.RoleDataScope;
import com.youlai.boot.framework.security.model.SecurityUserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Spring Security 工具类
 *
 * @author Ray
 * @since 2021/1/10
 */
public class SecurityUtils {

    public static Optional<SecurityUserDetails> getUser() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .map(Authentication::getPrincipal)
                .filter(SecurityUserDetails.class::isInstance)
                .map(SecurityUserDetails.class::cast);
    }

    public static Long getUserId() {
        return getUser().map(SecurityUserDetails::getUserId).orElse(null);
    }

    public static String getUsername() {
        return getUser().map(SecurityUserDetails::getUsername).orElse(null);
    }

    public static Long getDeptId() {
        return getUser().map(SecurityUserDetails::getDeptId).orElse(null);
    }

    public static List<RoleDataScope> getDataScopes() {
        return getUser().map(SecurityUserDetails::getDataScopes).orElse(List.of());
    }

    public static boolean canSwitchTenant() {
        return getUser().map(SecurityUserDetails::getCanSwitchTenant).orElse(false);
    }

    /**
     * 角色编码集合，不带 ROLE_ 前缀
     */
    public static Set<String> getRoles() {
        return getUser().map(SecurityUserDetails::getRoleCodes).orElse(Set.of());
    }

    public static boolean isRoot() {
        return getRoles().contains(SystemConstants.ROOT_ROLE_CODE);
    }

}
