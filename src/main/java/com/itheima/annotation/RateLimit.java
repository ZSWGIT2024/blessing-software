package com.itheima.annotation;

import java.lang.annotation.*;

/**
 * 接口限流注解
 * 标注在Controller方法上，基于Redis计数器实现固定窗口限流
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

    /** 限流标识（对应rate-limit.endpoints下的配置key） */
    String key() default "";

    /** 时间窗口内最大请求数，0表示使用全局默认配置 */
    int limit() default 0;

    /** 时间窗口（秒），0表示使用全局默认配置 */
    int windowSeconds() default 0;

    /** 限流身份维度 */
    IdentityType identityType() default IdentityType.USER_ID;

    /** 限流提示信息 */
    String message() default "操作过于频繁，请稍后再试";

    enum IdentityType {
        /** 仅按IP限流 */
        IP,
        /** 仅按用户ID限流 */
        USER_ID,
        /** IP和用户ID同时限流（任一触发即拦截） */
        BOTH
    }
}
