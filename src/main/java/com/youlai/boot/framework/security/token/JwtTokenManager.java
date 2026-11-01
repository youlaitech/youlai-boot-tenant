package com.youlai.boot.framework.security.token;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTPayload;
import cn.hutool.jwt.JWTUtil;
import com.youlai.boot.common.constant.JwtClaimConstants;
import com.youlai.boot.common.constant.RedisConstants;
import com.youlai.boot.common.constant.SecurityConstants;
import com.youlai.boot.common.exception.BusinessException;
import com.youlai.boot.common.result.ResultCode;
import com.youlai.boot.common.exception.TokenInvalidException;
import com.youlai.boot.framework.security.config.SecurityProperties;
import com.youlai.boot.framework.security.model.AuthenticationToken;
import com.youlai.boot.framework.security.model.RoleDataScope;
import com.youlai.boot.framework.security.model.SecurityUserDetails;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * JWT Token 管理器
 *
 * @author Ray.Hao
 * @since 2024/11/15
 */
@ConditionalOnProperty(value = "security.token.type", havingValue = "jwt")
@Service
public class JwtTokenManager implements TokenManager {

    // 允许的签名算法，防止 alg:none 等算法降级攻击
    private static final String ALLOWED_ALGORITHM = "HS256";

    private final SecurityProperties securityProperties;
    private final RedisTemplate<String, Object> redisTemplate;
    // JWT 签名密钥
    private final byte[] secretKey;

    public JwtTokenManager(SecurityProperties securityProperties, RedisTemplate<String, Object> redisTemplate) {
        this.securityProperties = securityProperties;
        this.redisTemplate = redisTemplate;
        this.secretKey = securityProperties.getToken().getJwt().getSecretKey().getBytes();
    }

    /**
     * 生成 accessToken + refreshToken
     */
    @Override
    public AuthenticationToken generateToken(Authentication authentication) {
        int accessTokenTimeToLive = (int) securityProperties.getToken().getAccessTokenTimeToLive().toSeconds();
        int refreshTokenTimeToLive = (int) securityProperties.getToken().getRefreshTokenTimeToLive().toSeconds();

        String accessToken = generateToken(authentication, accessTokenTimeToLive);
        String refreshToken = generateToken(authentication, refreshTokenTimeToLive, true);

        return AuthenticationToken.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(accessTokenTimeToLive)
                .build();
    }

    /**
     * 从 token 解析用户认证信息
     */
    @Override
    public Authentication parseToken(String token) {
        JWT jwt = JWTUtil.parseToken(token);
        if (!isAlgorithmAllowed(jwt) || !jwt.setKey(secretKey).verify()) {
            throw new TokenInvalidException(ResultCode.ACCESS_TOKEN_INVALID);
        }
        JSONObject payloads = jwt.getPayloads();
        SecurityUserDetails userDetails = new SecurityUserDetails();
        userDetails.setUserId(payloads.getLong(JwtClaimConstants.USER_ID));
        userDetails.setDeptId(payloads.getLong(JwtClaimConstants.DEPT_ID));
        userDetails.setTenantId(payloads.getLong(JwtClaimConstants.TENANT_ID));
        userDetails.setCanSwitchTenant(payloads.getBool(JwtClaimConstants.CAN_SWITCH_TENANT, false));

        JSONArray dataScopesArray = payloads.getJSONArray(JwtClaimConstants.DATA_SCOPES);
        if (dataScopesArray != null && !dataScopesArray.isEmpty()) {
            List<RoleDataScope> dataScopes = dataScopesArray.stream()
                    .map(obj -> {
                        JSONObject item = (JSONObject) obj;
                        String roleCode = item.getStr("roleCode");
                        Integer dataScope = item.getInt("dataScope");
                        JSONArray deptIdsArray = item.getJSONArray("customDeptIds");
                        List<Long> customDeptIds = null;
                        if (deptIdsArray != null) {
                            customDeptIds = deptIdsArray.toList(Long.class);
                        }
                        return new RoleDataScope(roleCode, dataScope, customDeptIds);
                    })
                    .collect(Collectors.toList());
            userDetails.setDataScopes(dataScopes);
        }

        userDetails.setUsername(payloads.getStr(JWTPayload.SUBJECT));
        Set<SimpleGrantedAuthority> authorities = payloads.getJSONArray(JwtClaimConstants.AUTHORITIES)
                .stream()
                .map(authority -> new SimpleGrantedAuthority(Convert.toStr(authority)))
                .collect(Collectors.toSet());

        return new UsernamePasswordAuthenticationToken(userDetails, "", authorities);
    }

    /**
     * 校验 accessToken 是否有效
     */
    @Override
    public boolean validateToken(String token) {
        return validateToken(token, false);
    }

    /**
     * 校验 refreshToken 是否有效
     */
    @Override
    public boolean validateRefreshToken(String refreshToken) {
        return validateToken(refreshToken, true);
    }

    /**
     * 通用 token 校验：签名 + token_version 版本号 + 撤销列表
     */
    private boolean validateToken(String token, boolean validateRefreshToken) {
        JWT jwt = JWTUtil.parseToken(token);
        if (!isAlgorithmAllowed(jwt)) {
            return false;
        }
        boolean isValid = jwt.setKey(secretKey).validate(0);

        if (isValid) {
            JSONObject payloads = jwt.getPayloads();
            String jti = payloads.getStr(JWTPayload.JWT_ID);
            if (validateRefreshToken) {
                boolean isRefreshToken = payloads.getBool(JwtClaimConstants.TOKEN_TYPE);
                if (!isRefreshToken) {
                    return false;
                }
            }
            Long userId = payloads.getLong(JwtClaimConstants.USER_ID);
            if (userId != null) {
                Integer tokenVersion = payloads.getInt(JwtClaimConstants.TOKEN_VERSION);
                String versionKey = StrUtil.format(RedisConstants.Auth.USER_TOKEN_VERSION, userId);
                Object currentVersionObj = redisTemplate.opsForValue().get(versionKey);
                int currentVersion = currentVersionObj != null ? Convert.toInt(currentVersionObj) : 0;
                if (tokenVersion == null || tokenVersion < currentVersion) {
                    return false;
                }
            }
            if (isTokenRevoked(jti)) {
                return false;
            }
        }
        return isValid;
    }

    /**
     * 使指定 token 失效（加入撤销列表）
     */
    @Override
    public void invalidateToken(String token) {
        if (StringUtils.isBlank(token)) {
            return;
        }
        if (token.startsWith(SecurityConstants.BEARER_TOKEN_PREFIX)) {
            token = token.substring(SecurityConstants.BEARER_TOKEN_PREFIX.length());
        }
        JWT jwt = JWTUtil.parseToken(token);
        if (!isAlgorithmAllowed(jwt) || !jwt.setKey(secretKey).verify()) {
            return;
        }
        JSONObject payloads = jwt.getPayloads();
        String jti = payloads.getStr(JWTPayload.JWT_ID);
        Integer expirationAt = payloads.getInt(JWTPayload.EXPIRES_AT);
        revokeTokenByJti(jti, expirationAt);
    }

    /**
     * 检查 jti 是否已被撤销
     */
    private boolean isTokenRevoked(String jti) {
        if (StringUtils.isBlank(jti)) {
            return false;
        }
        return Boolean.TRUE.equals(redisTemplate.hasKey(StrUtil.format(RedisConstants.Auth.REVOKED_JTI, jti)));
    }

    /**
     * 将 jti 写入 redis 撤销列表，TTL 跟随 token 剩余有效期
     */
    private void revokeTokenByJti(String jti, Integer expirationAt) {
        if (StringUtils.isBlank(jti)) {
            return;
        }
        String revokedJtiKey = StrUtil.format(RedisConstants.Auth.REVOKED_JTI, jti);
        if (expirationAt != null) {
            int currentTimeSeconds = Convert.toInt(System.currentTimeMillis() / 1000);
            if (expirationAt < currentTimeSeconds) {
                return;
            }
            int expirationIn = expirationAt - currentTimeSeconds;
            redisTemplate.opsForValue().set(revokedJtiKey, Boolean.TRUE, expirationIn, TimeUnit.SECONDS);
        } else {
            redisTemplate.opsForValue().set(revokedJtiKey, Boolean.TRUE);
        }
    }

    /**
     * 使某用户全部 token 失效（递增 redis 版本号）
     */
    @Override
    public void invalidateUserSessions(Long userId) {
        if (userId == null) {
            return;
        }
        String versionKey = StrUtil.format(RedisConstants.Auth.USER_TOKEN_VERSION, userId);
        redisTemplate.opsForValue().increment(versionKey);
    }

    /**
     * 用 refreshToken 换发新 accessToken
     */
    @Override
    public AuthenticationToken refreshToken(String refreshToken) {
        boolean isValid = validateRefreshToken(refreshToken);
        if (!isValid) {
            throw new BusinessException(ResultCode.REFRESH_TOKEN_INVALID);
        }
        Authentication authentication = parseToken(refreshToken);
        int accessTokenExpiration = (int) securityProperties.getToken().getAccessTokenTimeToLive().toSeconds();
        String newAccessToken = generateToken(authentication, accessTokenExpiration);
        return AuthenticationToken.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(accessTokenExpiration)
                .build();
    }

    private String generateToken(Authentication authentication, int ttl) {
        return generateToken(authentication, ttl, false);
    }

    /**
     * 构建 JWT payload 并签名生成 token
     */
    private String generateToken(Authentication authentication, int ttl, boolean isRefreshToken) {
        SecurityUserDetails userDetails = (SecurityUserDetails) authentication.getPrincipal();
        Map<String, Object> payload = new HashMap<>();
        payload.put(JwtClaimConstants.USER_ID, userDetails.getUserId());
        payload.put(JwtClaimConstants.DEPT_ID, userDetails.getDeptId());
        payload.put(JwtClaimConstants.TENANT_ID, userDetails.getTenantId());
        payload.put(JwtClaimConstants.CAN_SWITCH_TENANT, Boolean.TRUE.equals(userDetails.getCanSwitchTenant()));

        List<RoleDataScope> dataScopes = userDetails.getDataScopes();
        if (dataScopes != null && !dataScopes.isEmpty()) {
            List<Map<String, Object>> scopesList = dataScopes.stream()
                    .map(scope -> {
                        Map<String, Object> scopeMap = new HashMap<>();
                        scopeMap.put("roleCode", scope.getRoleCode());
                        scopeMap.put("dataScope", scope.getDataScope());
                        scopeMap.put("customDeptIds", scope.getCustomDeptIds());
                        return scopeMap;
                    })
                    .collect(Collectors.toList());
            payload.put(JwtClaimConstants.DATA_SCOPES, scopesList);
        }

        Set<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        payload.put(JwtClaimConstants.AUTHORITIES, roles);

        Long userId = userDetails.getUserId();
        int tokenVersion = 0;
        if (userId != null) {
            String versionKey = StrUtil.format(RedisConstants.Auth.USER_TOKEN_VERSION, userId);
            Object versionObj = redisTemplate.opsForValue().get(versionKey);
            tokenVersion = versionObj != null ? Convert.toInt(versionObj) : 0;
        }
        payload.put(JwtClaimConstants.TOKEN_VERSION, tokenVersion);

        Date now = new Date();
        payload.put(JWTPayload.ISSUED_AT, now);
        payload.put(JwtClaimConstants.TOKEN_TYPE, false);
        if (isRefreshToken) {
            payload.put(JwtClaimConstants.TOKEN_TYPE, true);
        }
        if (ttl != -1) {
            Date expiresAt = DateUtil.offsetSecond(now, ttl);
            payload.put(JWTPayload.EXPIRES_AT, expiresAt);
        }
        payload.put(JWTPayload.SUBJECT, authentication.getName());
        payload.put(JWTPayload.JWT_ID, IdUtil.simpleUUID());

        return JWTUtil.createToken(payload, secretKey);
    }

    /**
     * 校验 JWT 头部算法是否在允许的白名单中，防止 alg:none 等算法降级攻击
     *
     * @param jwt JWT 对象
     * @return 是否允许
     */
    private boolean isAlgorithmAllowed(JWT jwt) {
        Object algorithm = jwt.getHeader("alg");
        return algorithm != null && ALLOWED_ALGORITHM.equals(algorithm.toString());
    }
}