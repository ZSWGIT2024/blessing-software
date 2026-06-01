package com.itheima.service.impl;

import com.itheima.common.RedisConstants;
import com.itheima.config.RateLimitProperties;
import com.itheima.service.RateLimitService;
import com.itheima.utils.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimitServiceImpl implements RateLimitService {

    private final RedisUtil redisUtil;
    private final RateLimitProperties properties;

    // 兼容旧调用的硬编码默认值（Properties未配置时回退）
    private static final int MESSAGE_LIMIT = 30;
    private static final int FRIEND_APPLY_LIMIT = 5;
    private static final int FOLLOW_LIMIT = 50;
    private static final int GROUP_MSG_LIMIT = 30;
    private static final int WORLD_CHAT_LIMIT = 5;

    @Override
    public boolean checkRateLimit(String key, int limit, int windowSeconds) {
        try {
            Long count = redisUtil.increment(key, 1);
            if (count == 1) {
                redisUtil.expire(key, windowSeconds + 10, TimeUnit.SECONDS);
            }
            if (count > limit) {
                log.warn("频率限制触发 key:{} count:{} limit:{}", key, count, limit);
                return false;
            }
            return true;
        } catch (Exception e) {
            log.error("检查频率限制失败 key:{}", key, e);
            return true;
        }
    }

    @Override
    public boolean checkIpRate(String ip, int limit, int windowSeconds) {
        String bucket = bucketKey(windowSeconds);
        String key = String.format(RedisConstants.RATE_LIMIT_IP_KEY, ip, bucket);
        return checkRateLimit(key, limit, windowSeconds);
    }

    @Override
    public boolean checkUserRate(Integer userId, int limit, int windowSeconds) {
        String bucket = bucketKey(windowSeconds);
        String key = String.format(RedisConstants.RATE_LIMIT_USER_KEY, userId, bucket);
        return checkRateLimit(key, limit, windowSeconds);
    }

    @Override
    public boolean checkEndpointByIp(String endpointKey, String ip, int limit, int windowSeconds) {
        String key = String.format(RedisConstants.RATE_LIMIT_ENDPOINT_KEY, endpointKey, "ip:" + ip);
        return checkRateLimit(key, limit, windowSeconds);
    }

    @Override
    public boolean checkEndpointByUser(String endpointKey, Integer userId, int limit, int windowSeconds) {
        String key = String.format(RedisConstants.RATE_LIMIT_ENDPOINT_KEY, endpointKey, "uid:" + userId);
        return checkRateLimit(key, limit, windowSeconds);
    }

    @Override
    public void resetRateLimit(String key) {
        redisUtil.delete(key);
    }

    // ===== 兼容旧方法（WebSocket 路径仍在使用） =====

    @Override
    public boolean checkMessageRate(Integer userId) {
        String key = String.format(RedisConstants.RATE_LIMIT_KEY, "message", userId);
        return checkRateLimit(key, getEndpointLimit("message", MESSAGE_LIMIT), 60);
    }

    @Override
    public boolean checkFriendApplyRate(Integer userId) {
        String key = String.format(RedisConstants.RATE_LIMIT_KEY, "friend_apply", userId);
        return checkRateLimit(key, getEndpointLimit("friend-apply", FRIEND_APPLY_LIMIT), 3600);
    }

    @Override
    public boolean checkFollowRate(Integer userId) {
        String key = String.format(RedisConstants.RATE_LIMIT_KEY, "follow", userId);
        return checkRateLimit(key, getEndpointLimit("follow", FOLLOW_LIMIT), 3600);
    }

    @Override
    public boolean checkGroupMessageRate(Integer userId, String groupId) {
        String key = String.format(RedisConstants.RATE_LIMIT_KEY, "group_msg:" + groupId, userId);
        return checkRateLimit(key, getEndpointLimit("group-msg", GROUP_MSG_LIMIT), 60);
    }

    @Override
    public boolean checkWorldChatRate(Integer userId) {
        String key = String.format(RedisConstants.RATE_LIMIT_KEY, "world_chat", userId);
        return checkRateLimit(key, getEndpointLimit("world-chat", WORLD_CHAT_LIMIT), 60);
    }

    private int getEndpointLimit(String configKey, int fallback) {
        RateLimitProperties.EndpointConfig cfg = properties.getEndpoints().get(configKey);
        return (cfg != null && cfg.getLimit() > 0) ? cfg.getLimit() : fallback;
    }

    /** 生成固定窗口分桶标识，如 "20260530-1430" */
    private String bucketKey(int windowSeconds) {
        long now = System.currentTimeMillis() / 1000;
        long bucket = now / windowSeconds;
        return String.valueOf(bucket);
    }
}
