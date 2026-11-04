package com.youlai.boot.framework.security.port;

import java.util.Set;

/**
 * 权限查询端口
 *
 * @see com.youlai.boot.system.adapter.security.PermissionAdapter
 */
public interface PermissionPort {

    /**
     * 按角色编码查询权限标识，如 "sys:user:create"
     */
    Set<String> getRolePerms(Set<String> roleCodes);
}
