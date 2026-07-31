package com.youlai.boot.common.exception;

import lombok.Getter;

/**
 * 鏁版嵁鏉冮檺寮傚父
 * <p>
 * 褰撴暟鎹潈闄愭嫤鎴櫒鎷兼帴SQL鏉′欢澶辫触鏃舵姏鍑猴紝灞炰簬绯荤粺绾у紓甯革紝闈炰笟鍔″紓甯搞€? *
 * @author zc
 * @since 2.0.0
 */
@Getter
public class DataPermissionException extends RuntimeException {

    private final String mappedStatementId;

    public DataPermissionException(String mappedStatementId, String message) {
        super(message);
        this.mappedStatementId = mappedStatementId;
    }

    public DataPermissionException(String mappedStatementId, String message, Throwable cause) {
        super(message, cause);
        this.mappedStatementId = mappedStatementId;
    }

}