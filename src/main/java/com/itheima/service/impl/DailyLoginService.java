package com.itheima.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.concurrent.TimeUnit;

/**
 * 每日登录检查服务
 * 使用Redis SETNX保证每日仅执行一次，解决Token自动续期导致
 * 用户长期不显式登录而无法触发每日登录奖励的问题
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DailyLoginService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final AsyncTaskService asyncTaskService;

    private static final String DAILY_LOGIN_KEY_PREFIX = "daily:login:";

    /**
     * 处理每日登录检查（可在拦截器、Token刷新、显式登录等任意场景调用）
     * Redis SETNX保证原子性，高并发下仅首次调用触发实际更新
     *
     * @param userId   用户ID
     * @param clientIp 客户端IP
     */
    public void processDailyLogin(Integer userId, String clientIp) {
        if (userId == null) return;

        LocalDate today = LocalDate.now();
        String key = DAILY_LOGIN_KEY_PREFIX + userId + ":" + today;

        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(key, "1", Duration.ofDays(1));

        if (Boolean.TRUE.equals(acquired)) {
            log.info("今日首次登录触发: userId={}, ip={}", userId, clientIp);
            asyncTaskService.updateDailyLoginInfo(userId, clientIp);
        }
    }
}
