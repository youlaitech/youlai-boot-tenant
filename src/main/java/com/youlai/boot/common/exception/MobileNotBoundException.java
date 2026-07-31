package com.youlai.boot.common.exception;

import org.springframework.security.core.AuthenticationException;

/**
 * 寰俊灏忕▼搴忕櫥褰曟椂鎵嬫満鍙锋湭缁戝畾寮傚父銆? * <p>
 * 鎼哄甫 openid 鍜?sessionKey 渚涘墠绔紩瀵肩敤鎴峰畬鎴愭墜鏈哄彿缁戝畾銆? *
 * @author Ray.Hao
 * @since 3.1.0
 */
public class MobileNotBoundException extends AuthenticationException {

    private final String openid;
    private final String sessionKey;

    public MobileNotBoundException(String openid, String sessionKey) {
        super("闇€瑕佺粦瀹氭墜鏈哄彿");
        this.openid = openid;
        this.sessionKey = sessionKey;
    }

    public String getOpenid() {
        return openid;
    }

    public String getSessionKey() {
        return sessionKey;
    }
}