package com.itheima.interceptors;

import com.itheima.config.RateLimitProperties;
import com.itheima.exception.RateLimitException;
import com.itheima.service.RateLimitService;
import com.itheima.utils.RequestUtils;
import com.itheima.utils.ThreadLocalUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;

/**
 * 全局限流拦截器（Layer 1）
 * 对每个请求按 IP + User-ID 进行固定窗口计数限流
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private final RateLimitService rateLimitService;
    private final RateLimitProperties properties;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!properties.isEnabled()) {
            return true;
        }

        String clientIp = RequestUtils.getClientIp(request);

        // IP 级别限流
        RateLimitProperties.IpConfig ipConfig = properties.getIp();
        if (ipConfig.isEnabled()) {
            if (!rateLimitService.checkIpRate(clientIp, ipConfig.getLimit(), ipConfig.getWindowSeconds())) {
                log.warn("全局IP限流触发 ip:{}", clientIp);
                throw new RateLimitException("请求过于频繁，请稍后再试", ipConfig.getWindowSeconds());
            }
        }

        // 用户ID 级别限流（仅已认证用户）
        RateLimitProperties.UserConfig userConfig = properties.getUser();
        if (userConfig.isEnabled()) {
            Integer userId = getUserId();
            if (userId != null) {
                if (!rateLimitService.checkUserRate(userId, userConfig.getLimit(), userConfig.getWindowSeconds())) {
                    log.warn("全局用户限流触发 userId:{}", userId);
                    throw new RateLimitException("操作过于频繁，请稍后再试", userConfig.getWindowSeconds());
                }
            }
        }

        return true;
    }

    private Integer getUserId() {
        try {
            Map<String, Object> claims = ThreadLocalUtil.get();
            if (claims != null) {
                Object id = claims.get("id");
                if (id instanceof Integer) {
                    return (Integer) id;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
