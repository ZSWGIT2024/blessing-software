package com.itheima.service.impl;

import com.itheima.dto.ChatMessageDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 离线消息服务 — Redis 存储 + Lua 脚本原子化操作
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OfflineMessageService {

    private final RedisTemplate<String, Object> redisTemplate;

    private static final String OFFLINE_KEY_PREFIX = "offline:msg:";
    private static final String OFFLINE_GROUP_KEY_PREFIX = "offline:group:";
    private static final Duration MESSAGE_TTL = Duration.ofDays(7);

    /**
     * Lua 脚本：原子化 LRANGE + DEL，避免并发场景下 range/delete 之间消息丢失
     */
    private static final RedisScript<List> ATOMIC_DRAIN_SCRIPT = RedisScript.of(
        "local msgs = redis.call('LRANGE', KEYS[1], 0, -1) " +
        "if #msgs > 0 then redis.call('DEL', KEYS[1]) end " +
        "return msgs",
        List.class
    );

    // ==================== 好友私信离线消息 ====================

    /**
     * 保存离线消息（存到 Redis List）
     */
    public void saveOfflineMessage(Integer userId, ChatMessageDTO message) {
        message.setOffline(true);
        String key = OFFLINE_KEY_PREFIX + userId;
        redisTemplate.opsForList().rightPush(key, message);
        redisTemplate.expire(key, MESSAGE_TTL);
        log.info("已保存用户 {} 的离线消息: {}", userId, message.getContent());
    }

    /**
     * 原子化获取并删除该用户的所有离线消息
     */
    @SuppressWarnings("unchecked")
    public List<ChatMessageDTO> getAndClearOfflineMessages(Integer userId) {
        String key = OFFLINE_KEY_PREFIX + userId;
        List<Object> rawList = redisTemplate.execute(ATOMIC_DRAIN_SCRIPT, Collections.singletonList(key));
        List<ChatMessageDTO> messages = new ArrayList<>();
        if (rawList != null && !rawList.isEmpty()) {
            for (Object obj : rawList) {
                if (obj instanceof ChatMessageDTO) {
                    messages.add((ChatMessageDTO) obj);
                }
            }
            log.info("已拉取并删除用户 {} 的 {} 条离线消息", userId, messages.size());
        }
        return messages;
    }

    public Long getOfflineMessageCount(Integer userId) {
        String key = OFFLINE_KEY_PREFIX + userId;
        Long size = redisTemplate.opsForList().size(key);
        return size != null ? size : 0L;
    }

    // ==================== 群聊离线消息 ====================

    /**
     * 保存离线群消息（存到 Redis List）
     */
    public void saveOfflineGroupMessage(Integer userId, String groupId, Object message) {
        String key = OFFLINE_GROUP_KEY_PREFIX + groupId + ":" + userId;
        redisTemplate.opsForList().rightPush(key, message);
        redisTemplate.expire(key, MESSAGE_TTL);
        log.info("已保存用户 {} 在群 {} 的离线消息", userId, groupId);
    }

    /**
     * 原子化获取并删除该用户在指定群的离线消息
     */
    @SuppressWarnings("unchecked")
    public List<Object> getAndClearOfflineGroupMessages(Integer userId, String groupId) {
        String key = OFFLINE_GROUP_KEY_PREFIX + groupId + ":" + userId;
        List<Object> messages = redisTemplate.execute(ATOMIC_DRAIN_SCRIPT, Collections.singletonList(key));
        if (messages == null) messages = Collections.emptyList();
        if (!messages.isEmpty()) {
            log.info("已拉取并删除用户 {} 在群 {} 的 {} 条离线消息", userId, groupId, messages.size());
        }
        return messages;
    }

    /**
     * 获取并删除用户所有群的离线消息（每个 key 的 drain 操作原子化）
     */
    @SuppressWarnings("unchecked")
    public Map<String, List<Object>> getAllOfflineGroupMessages(Integer userId) {
        String pattern = OFFLINE_GROUP_KEY_PREFIX + "*:" + userId;
        Map<String, List<Object>> result = new java.util.LinkedHashMap<>();

        java.util.Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null) {
            for (String key : keys) {
                String groupId = key.substring(OFFLINE_GROUP_KEY_PREFIX.length(), key.lastIndexOf(":"));
                List<Object> msgs = redisTemplate.execute(ATOMIC_DRAIN_SCRIPT, Collections.singletonList(key));
                if (msgs != null && !msgs.isEmpty()) {
                    result.put(groupId, new ArrayList<>(msgs));
                }
            }
        }
        log.info("已拉取并删除用户 {} 的 {} 个群的离线消息", userId, result.size());
        return result;
    }
}
