package com.itheima.aspect;

import com.itheima.annotation.RateLimit;
import com.itheima.annotation.RateLimit.IdentityType;
import com.itheima.config.RateLimitProperties;
import com.itheima.exception.RateLimitException;
import com.itheima.service.RateLimitService;
import com.itheima.utils.RequestUtils;
import com.itheima.utils.ThreadLocalUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.Map;

/**
 * 接口级限流切面（Layer 2）
 * 拦截 @RateLimit 注解，按配置维度进行精确限流
 */
@Slf4j
@Aspect
@Component
@Order(2)
@RequiredArgsConstructor
public class RateLimitAspect {

    private final RateLimitService rateLimitService;
    private final RateLimitProperties properties;

    @Around("@annotation(com.itheima.annotation.RateLimit)")
    public Object checkRateLimit(ProceedingJoinPoint joinPoint) throws Throwable {
        if (!properties.isEnabled()) {
            return joinPoint.proceed();
        }

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        RateLimit annotation = method.getAnnotation(RateLimit.class);

        String endpointKey = resolveKey(annotation, method);
        int limit = resolveLimit(annotation, endpointKey);
        int windowSeconds = resolveWindowSeconds(annotation, endpointKey);

        boolean blocked = false;
        IdentityType identityType = annotation.identityType();

        if (identityType == IdentityType.IP || identityType == IdentityType.BOTH) {
            String ip = getClientIp();
            if (!rateLimitService.checkEndpointByIp(endpointKey, ip, limit, windowSeconds)) {
                log.warn("接口限流(IP)触发 endpoint:{} ip:{}", endpointKey, ip);
                blocked = true;
            }
        }

        if (!blocked && (identityType == IdentityType.USER_ID || identityType == IdentityType.BOTH)) {
            Integer userId = getUserId();
            if (userId != null) {
                if (!rateLimitService.checkEndpointByUser(endpointKey, userId, limit, windowSeconds)) {
                    log.warn("接口限流(USER)触发 endpoint:{} userId:{}", endpointKey, userId);
                    blocked = true;
                }
            }
        }

        if (blocked) {
            throw new RateLimitException(
                    annotation.message().isEmpty() ? "操作过于频繁，请稍后再试" : annotation.message(),
                    windowSeconds
            );
        }

        return joinPoint.proceed();
    }

    private String resolveKey(RateLimit annotation, Method method) {
        if (!annotation.key().isEmpty()) {
            return annotation.key();
        }
        return method.getDeclaringClass().getSimpleName() + "." + method.getName();
    }

    private int resolveLimit(RateLimit annotation, String endpointKey) {
        if (annotation.limit() > 0) {
            return annotation.limit();
        }
        RateLimitProperties.EndpointConfig cfg = properties.getEndpoints().get(endpointKey);
        if (cfg != null && cfg.getLimit() > 0) {
            return cfg.getLimit();
        }
        return properties.getDefaultEndpoint().getLimit();
    }

    private int resolveWindowSeconds(RateLimit annotation, String endpointKey) {
        if (annotation.windowSeconds() > 0) {
            return annotation.windowSeconds();
        }
        RateLimitProperties.EndpointConfig cfg = properties.getEndpoints().get(endpointKey);
        if (cfg != null && cfg.getWindowSeconds() > 0) {
            return cfg.getWindowSeconds();
        }
        return properties.getDefaultEndpoint().getWindowSeconds();
    }

    private String getClientIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                return RequestUtils.getClientIp(request);
            }
        } catch (Exception ignored) {
        }
        return "unknown";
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
