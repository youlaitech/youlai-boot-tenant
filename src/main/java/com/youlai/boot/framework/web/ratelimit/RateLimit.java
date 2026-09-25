package com.youlai.boot.framework.web.ratelimit;

import java.lang.annotation.*;

/**
 * 接口限流
 * <p>标注在 Controller 方法上，Redis 滑动窗口限流</p>
 *
 * @author Ray.Hao
 * @since 4.3.1
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

    /**
     * 窗口内允许的最大请求数。
     * <p>{@code <=0} 时使用全局默认值 {@code rate-limit.default-limit}.</p>
     */
    int limit() default 0;

    /**
     * 滑动窗口大小（秒）。
     * <p>{@code <=0} 时使用全局默认值 {@code rate-limit.default-window}.</p>
     */
    int window() default 0;
}
