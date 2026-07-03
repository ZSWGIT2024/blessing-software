package com.itheima.config;

import com.itheima.interceptors.LoginInterceptor;
import com.itheima.interceptors.RateLimitInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final LoginInterceptor loginInterceptor;
    private final RateLimitInterceptor rateLimitInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 全局限流拦截器（最外层，所有请求）
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/error", "/actuator/**");
        // 登录认证拦截器
        registry.addInterceptor(loginInterceptor)
                .excludePathPatterns("/user/register", "/user/login", "/user/loginByCode", "/user/captcha",
                        "/user/sendSMSCode", "/user/resetPwdByCode", "/user/refreshToken",
                        "/welcomePage/active");
    }
}
