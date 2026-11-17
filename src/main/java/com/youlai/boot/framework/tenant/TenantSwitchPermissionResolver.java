package com.youlai.boot.framework.tenant;

import cn.hutool.core.collection.CollectionUtil;
import com.youlai.boot.common.constant.SystemConstants;
import com.youlai.boot.framework.security.port.PermissionPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.PatternMatchUtils;

import java.util.Objects;
import java.util.Set;

/**
 * 租户切换权限判定：超级管理员放行，其余按 {@code sys:tenant:switch} 匹配，支持通配
 *
 * @author Ray.Hao
 * @since 4.8.3
 */
@Component
@RequiredArgsConstructor
public class TenantSwitchPermissionResolver {

    private final PermissionPort permissionPort;

    /**
     * 判断角色集合是否具备租户切换权限
     *
     * @param roles 角色编码集合
     * @return 是否具备租户切换权限
     */
    public boolean resolve(Set<String> roles) {
        if (CollectionUtil.isEmpty(roles)) {
            return false;
        }
        if (roles.contains(SystemConstants.ROOT_ROLE_CODE)) {
            return true;
        }
        Set<String> perms = permissionPort.getRolePerms(roles);
        if (CollectionUtil.isEmpty(perms)) {
            return false;
        }
        return perms.stream()
                .filter(Objects::nonNull)
                .anyMatch(perm -> PatternMatchUtils.simpleMatch(perm, SystemConstants.TENANT_SWITCH_PERMISSION));
    }
}
