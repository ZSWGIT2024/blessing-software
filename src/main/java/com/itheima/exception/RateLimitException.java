package com.itheima.exception;

/**
 * 限流异常
 * 触发频率限制时抛出，由GlobalExceptionHandler统一处理返回HTTP 429
 */
public class RateLimitException extends RuntimeException {

    private final long retryAfterSeconds;

    public RateLimitException(String message, long retryAfterSeconds) {
        super(message);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
