package com.youlai.boot.framework.security.model;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.youlai.boot.common.constant.SecurityConstants;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户详情
 *
 * @author Ray.Hao
 * @since 3.0.0
 */
@Data
@NoArgsConstructor
public class SecurityUserDetails implements UserDetails {

    private static final long serialVersionUID = 1L;

    private Long userId;

    private Long deptId;

    private Long tenantId;

    private String username;

    @ToString.Exclude
    private String password;

    private String nickname;

    private String avatar;

    private String mobile;

    private String email;

    private Integer gender;

    // 状态（1:启用 其它:禁用）
    private Integer status;

    private Boolean canSwitchTenant;

    // 角色编码集合（不带 ROLE_ 前缀）
    private Set<String> roleCodes;

    private List<RoleDataScope> dataScopes;

    /**
     * 构造函数：根据用户认证信息初始化用户详情对象
     *
     * @param user 用户认证信息对象 {@link SecurityUser}
     */
    public SecurityUserDetails(SecurityUser user) {
        this.userId = user.getUserId();
        this.username = user.getUsername();
        this.password = user.getPassword();
        this.deptId = user.getDeptId();
        this.tenantId = user.getTenantId();
        this.nickname = user.getNickname();
        this.avatar = user.getAvatar();
        this.mobile = user.getMobile();
        this.email = user.getEmail();
        this.gender = user.getGender();
        this.status = user.getStatus();
        this.canSwitchTenant = user.getCanSwitchTenant();
        this.dataScopes = user.getDataScopes();
        this.roleCodes = user.getRoles();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (CollectionUtil.isEmpty(roleCodes)) {
            return Collections.emptySet();
        }
        return roleCodes.stream()
                .map(role -> new SimpleGrantedAuthority(SecurityConstants.ROLE_PREFIX + role))
                .collect(Collectors.toSet());
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return ObjectUtil.equal(status, 1);
    }
}
