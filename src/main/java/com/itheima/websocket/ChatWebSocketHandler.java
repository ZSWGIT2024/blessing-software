// 新建文件：com/itheima/websocket/ChatWebSocketHandler.java
package com.itheima.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itheima.dto.ChatMessageDTO;
import com.itheima.dto.FriendRelationDTO;
import com.itheima.dto.UserSimpleDTO;
import com.itheima.mapper.ChatGroupMemberMapper;
import com.itheima.mapper.SocialMapper;
import com.itheima.mapper.UserMapper;
import com.itheima.pojo.ChatMessage;
import com.itheima.pojo.Result;
import com.itheima.service.GroupChatService;
import com.itheima.service.SocialService;
import com.itheima.service.WorldChatService;
import com.itheima.service.impl.OfflineMessageService;
import com.itheima.service.RateLimitService;
import com.itheima.service.impl.SensitiveFilterService;
import com.itheima.service.impl.SocialCacheService;
import com.itheima.utils.TimeUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import org.springframework.scheduling.annotation.Scheduled;

import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler extends TextWebSocketHandler {

    // 存储所有在线用户的会话 <userId, WebSocketSession>
    private static final Map<Integer, WebSocketSession> onlineSessions = new ConcurrentHashMap<>();

    // 存储用户与session的映射（一个用户可能有多个session，比如多设备登录）
    private static final Map<Integer, Map<String, WebSocketSession>> userSessions = new ConcurrentHashMap<>();

    // 记录每个用户最后心跳时间（用于检测僵死连接）
    private static final Map<Integer, Long> lastHeartbeat = new ConcurrentHashMap<>();

    private final OfflineMessageService offlineMessageService;
    private final ObjectMapper objectMapper;
    private final SocialService socialService;
    private final SocialCacheService cacheService;
    private final SocialMapper socialMapper;
    private final UserMapper userMapper;
    private final ChatGroupMemberMapper groupMemberMapper;
    private final GroupChatService groupChatService;
    private final WorldChatService worldChatService;
    private final RateLimitService rateLimitService;
    private final SensitiveFilterService sensitiveFilterService;

    /**
     * 服务器启动时重置所有在线状态（避免旧实例残留的 online 状态）
     */
    @PostConstruct
    public void resetStaleOnlineStatus() {
        int updated = userMapper.resetAllOnlineStatus();
        log.info("服务器启动：已重置 {} 个用户的在线状态为离线", updated);
    }

    /**
     * 连接建立后的回调
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Integer userId = (Integer) session.getAttributes().get("userId");

        // 存储session
        onlineSessions.put(userId, session);

        // 处理多设备登录
        userSessions.computeIfAbsent(userId, k -> new ConcurrentHashMap<>())
                .put(session.getId(), session);

        log.info("用户 {} 已连接WebSocket，当前在线人数: {}", userId, onlineSessions.size());

        // 记录心跳时间
        lastHeartbeat.put(userId, System.currentTimeMillis());

        // 更新用户在线状态
        userMapper.updateUserOnlineStatus(userId, "online");

        // 广播用户上线消息给好友和群聊成员
        broadcastUserStatus(userId, "online");

        // 广播在线人数变化
        broadcastOnlineCount();

        // 发送连接成功消息给客户端
        Map<String, Object> welcomeMsg = new HashMap<>();
        welcomeMsg.put("type", "connected");
        welcomeMsg.put("message", "连接成功");
        welcomeMsg.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(welcomeMsg)));
    }

    /**
     * 处理接收到的文本消息
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        Integer senderId = (Integer) session.getAttributes().get("userId");

        try {
            // 解析消息
            Map<String, Object> payload = objectMapper.readValue(message.getPayload(), Map.class);
            String type = (String) payload.get("type");

            log.info("收到WebSocket消息 - 发送者: {}, 类型: {}", senderId, type);

            switch (type) {
                case "message":
                    // 处理聊天消息
                    handleChatMessage(senderId, payload);
                    break;

                case "typing":
                    // 处理输入状态
                    handleTypingStatus(senderId, payload);
                    break;

                case "read":
                    // 处理已读回执
                    handleReadReceipt(senderId, payload);
                    break;

                case "ping":
                    // 处理心跳
                    handlePing(session);
                    break;

                case "group_message":
                    // 处理群聊消息
                    handleGroupMessage(senderId, payload);
                    break;

                case "world_message":
                    // 处理世界聊天消息
                    handleWorldMessage(senderId, payload);
                    break;

                case "group_read":
                    // 处理群聊已读回执
                    handleGroupReadReceipt(senderId, payload);
                    break;

                default:
                    log.warn("未知的消息类型: {}", type);
            }
        } catch (Exception e) {
            log.error("处理WebSocket消息失败", e);

            // 发送错误消息给客户端
            Map<String, Object> errorMsg = new HashMap<>();
            errorMsg.put("type", "error");
            errorMsg.put("message", "消息处理失败: " + e.getMessage());
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(errorMsg)));
        }
    }

    /**
     * 处理聊天消息
     */
    private void handleChatMessage(Integer senderId, Map<String, Object> payload) throws Exception {
        Integer receiverId = (Integer) payload.get("receiverId");
        String content = (String) payload.get("content");
        String contentType = (String) payload.get("contentType");
        String chatType = (String) payload.get("chatType");
        String messageId = (String) payload.get("messageId");
        Long timestamp = TimeUtils.toTimestamp(payload.get("timestamp"));

        // 0. 敏感词过滤
        String filteredContent = sensitiveFilterService.filter(content);
        if (filteredContent == null) {
            Map<String, Object> errorMsg = new HashMap<>();
            errorMsg.put("type", "error");
            errorMsg.put("message", "消息内容包含敏感词，请修改后重新发送");
            WebSocketSession senderSession = onlineSessions.get(senderId);
            if (senderSession != null && senderSession.isOpen()) {
                senderSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(errorMsg)));
            }
            return;
        }
        List<String> sensitiveWords = sensitiveFilterService.findAllSensitiveWords(content);
        boolean isFiltered = !sensitiveWords.isEmpty();

        // 1. 先将消息持久化到数据库（无论对方是否在线）
        try {
            ChatMessage dbMsg = new ChatMessage();
            dbMsg.setMessageId(messageId);
            dbMsg.setSenderId(senderId);
            dbMsg.setReceiverId(receiverId);
            dbMsg.setChatType(chatType != null ? chatType : "friend");
            dbMsg.setContentType(contentType != null ? contentType : "text");
            dbMsg.setContent(filteredContent);
            dbMsg.setOriginalContent(content);
            dbMsg.setStatus("sent");
            dbMsg.setDeliveredTime(LocalDateTime.now());
            dbMsg.setIsFiltered(isFiltered);
            dbMsg.setFilteredWords(isFiltered ? String.join(",", sensitiveWords) : null);
            socialMapper.insertChatMessage(dbMsg);
        } catch (Exception e) {
            log.error("持久化消息到数据库失败 messageId:{}", messageId, e);
        }

        // 构建要发送的消息
        Map<String, Object> messageToSend = new HashMap<>();
        messageToSend.put("type", "message");
        messageToSend.put("senderId", senderId);
        messageToSend.put("receiverId", receiverId);
        messageToSend.put("content", filteredContent);
        messageToSend.put("contentType", contentType);
        messageToSend.put("chatType", chatType);
        messageToSend.put("messageId", messageId);
        messageToSend.put("filtered", isFiltered);
        if (isFiltered) {
            messageToSend.put("filteredWords", sensitiveWords);
        }
        messageToSend.put("timestamp", timestamp != null ? timestamp : System.currentTimeMillis());

        // 获取发送者信息
        Map<String, Object> senderInfo = getUserSimpleInfo(senderId);
        messageToSend.put("senderName", senderInfo.get("nickname"));
        messageToSend.put("senderAvatar", senderInfo.get("avatar"));
        messageToSend.put("senderAvatarFrame", senderInfo.get("avatarFrame"));

        // 尝试发送给接收者（如果在线）
        WebSocketSession receiverSession = onlineSessions.get(receiverId);
        if (receiverSession != null && receiverSession.isOpen()) {
            receiverSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(messageToSend)));
            log.info("实时消息已发送: {} -> {}", senderId, receiverId);

            // 发送已送达回执给发送者
            sendDeliveryReceipt(senderId, messageId, "delivered");
        } else {
            log.info("接收者 {} 不在线，消息将作为离线消息", receiverId);
            // 缓存离线消息到 Redis（用于用户上线后快速推送）
            cacheOfflineMessage(receiverId, messageToSend);

            // 通知发送者对方不在线
            Map<String, Object> offlineNotice = new HashMap<>();
            offlineNotice.put("type", "offline");
            offlineNotice.put("receiverId", receiverId);
            offlineNotice.put("messageId", messageId);
            offlineNotice.put("timestamp", System.currentTimeMillis());

            WebSocketSession senderSession = onlineSessions.get(senderId);
            if (senderSession != null && senderSession.isOpen()) {
                senderSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(offlineNotice)));
            }
        }

        // 更新未读消息计数缓存
        cacheService.incrementUnreadCount(receiverId, senderId);
    }

    /**
     * 处理输入状态
     */
    private void handleTypingStatus(Integer senderId, Map<String, Object> payload) throws Exception {
        Integer receiverId = (Integer) payload.get("receiverId");
        Boolean isTyping = (Boolean) ((Map<String, Object>) payload.get("content")).get("isTyping");

        Map<String, Object> typingMsg = new HashMap<>();
        typingMsg.put("type", "typing");
        typingMsg.put("senderId", senderId);
        typingMsg.put("isTyping", isTyping);
        typingMsg.put("timestamp", System.currentTimeMillis());

        // 转发输入状态给接收者
        WebSocketSession receiverSession = onlineSessions.get(receiverId);
        if (receiverSession != null && receiverSession.isOpen()) {
            receiverSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(typingMsg)));
        }
    }

    /**
     * 处理已读回执
     */
    private void handleReadReceipt(Integer readerId, Map<String, Object> payload) throws Exception {
        Integer senderId = (Integer) payload.get("receiverId"); // 消息的发送者
        String messageId = (String) ((Map<String, Object>) payload.get("content")).get("messageId");

        Map<String, Object> readReceipt = new HashMap<>();
        readReceipt.put("type", "read");
        readReceipt.put("readerId", readerId);
        readReceipt.put("messageId", messageId);
        readReceipt.put("timestamp", System.currentTimeMillis());

        // 转发已读回执给发送者
        WebSocketSession senderSession = onlineSessions.get(senderId);
        if (senderSession != null && senderSession.isOpen()) {
            senderSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(readReceipt)));
        }

        // 重置未读计数
        cacheService.resetUnreadCount(senderId, readerId);
    }

    /**
     * 处理心跳
     */
    private void handlePing(WebSocketSession session) throws Exception {
        Integer userId = (Integer) session.getAttributes().get("userId");
        if (userId != null) {
            lastHeartbeat.put(userId, System.currentTimeMillis());
        }
        Map<String, Object> pong = new HashMap<>();
        pong.put("type", "pong");
        pong.put("timestamp", System.currentTimeMillis());
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(pong)));
    }

    /**
     * 发送送达回执
     */
    private void sendDeliveryReceipt(Integer senderId, String messageId, String status) throws Exception {
        Map<String, Object> receipt = new HashMap<>();
        receipt.put("type", "receipt");
        receipt.put("messageId", messageId);
        receipt.put("status", status);
        receipt.put("timestamp", System.currentTimeMillis());

        WebSocketSession senderSession = onlineSessions.get(senderId);
        if (senderSession != null && senderSession.isOpen()) {
            senderSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(receipt)));
        }
    }

    /**
     * 广播用户状态变化给好友和群聊成员
     */
    private void broadcastUserStatus(Integer userId, String status) throws Exception {
        Map<String, Object> statusMsg = new HashMap<>();
        statusMsg.put("type", "user_status");
        statusMsg.put("userId", userId);
        statusMsg.put("status", status);
        statusMsg.put("timestamp", System.currentTimeMillis());
        String statusJson = objectMapper.writeValueAsString(statusMsg);

        // 1. 广播给在线好友
        Result<List<FriendRelationDTO>> friendsResult = socialService.getFriendList(userId);
        if (friendsResult.getCode() == 0 && friendsResult.getData() != null) {
            for (FriendRelationDTO friend : friendsResult.getData()) {
                WebSocketSession friendSession = onlineSessions.get(friend.getFriendId());
                if (friendSession != null && friendSession.isOpen()) {
                    friendSession.sendMessage(new TextMessage(statusJson));
                }
            }
        }

        // 2. 广播给群聊中的在线成员
        try {
            List<String> userGroups = groupMemberMapper.selectGroupIdsByMember(userId);
            if (userGroups != null) {
                for (String groupId : userGroups) {
                    List<Integer> memberIds = groupMemberMapper.selectMemberIdsByGroup(groupId);
                    if (memberIds != null) {
                        for (Integer memberId : memberIds) {
                            if (!memberId.equals(userId)) {
                                WebSocketSession memberSession = onlineSessions.get(memberId);
                                if (memberSession != null && memberSession.isOpen()) {
                                    memberSession.sendMessage(new TextMessage(statusJson));
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.debug("广播群聊状态变化失败 userId={}: {}", userId, e.getMessage());
        }
    }

    /** 获取当前在线人数 */
    public static int getOnlineCount() {
        return onlineSessions.size();
    }

    /** 广播在线人数变化给所有在线用户 */
    private void broadcastOnlineCount() {
        Map<String, Object> countMsg = new HashMap<>();
        countMsg.put("type", "online_count");
        countMsg.put("count", onlineSessions.size());
        countMsg.put("timestamp", System.currentTimeMillis());
        try {
            String countJson = objectMapper.writeValueAsString(countMsg);
            for (WebSocketSession session : onlineSessions.values()) {
                try {
                    if (session.isOpen()) {
                        session.sendMessage(new TextMessage(countJson));
                    }
                } catch (Exception e) {
                    log.debug("广播在线人数失败: {}", e.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("构建在线人数消息失败", e);
        }
    }

    /**
     * 定时清理僵死连接（超过90秒无心跳的会话）
     */
    public void cleanupStaleSessions() {
        long now = System.currentTimeMillis();
        long timeout = 90_000; // 90秒超时
        List<Integer> staleUserIds = new java.util.ArrayList<>();

        for (Map.Entry<Integer, Long> entry : lastHeartbeat.entrySet()) {
            if (now - entry.getValue() > timeout) {
                staleUserIds.add(entry.getKey());
            }
        }

        for (Integer userId : staleUserIds) {
            WebSocketSession session = onlineSessions.get(userId);
            if (session != null) {
                try {
                    log.warn("清理僵死连接: userId={}", userId);
                    session.close(CloseStatus.SESSION_NOT_RELIABLE);
                } catch (Exception e) {
                    log.error("关闭僵死连接失败 userId={}", userId, e);
                }
                // 从 userSessions 中移除该 session
                Map<String, WebSocketSession> sessions = userSessions.get(userId);
                if (sessions != null) {
                    sessions.remove(session.getId());
                    if (sessions.isEmpty()) {
                        userSessions.remove(userId);
                        onlineSessions.remove(userId);
                        lastHeartbeat.remove(userId);
                        userMapper.updateUserOnlineStatus(userId, "offline");
                        try {
                            broadcastUserStatus(userId, "offline");
                        } catch (Exception ex) {
                            log.debug("广播离线状态失败: {}", ex.getMessage());
                        }
                    } else {
                        // 仍有其他活跃会话，切换到剩余会话
                        WebSocketSession remaining = sessions.values().iterator().next();
                        onlineSessions.put(userId, remaining);
                    }
                } else {
                    onlineSessions.remove(userId);
                    lastHeartbeat.remove(userId);
                }
            } else {
                lastHeartbeat.remove(userId);
            }
        }

        if (!staleUserIds.isEmpty()) {
            log.info("已清理 {} 个僵死连接，当前在线人数: {}", staleUserIds.size(), onlineSessions.size());
            broadcastOnlineCount();
        }
    }

    /**
     * 获取用户在群中的昵称（nickname_in_group）
     * <p>
     * 用于群聊消息中优先展示群内昵称，未设置时返回null由调用方回退到全局昵称/用户名。
     * </p>
     */
    private String getGroupNickname(Integer userId, String groupId) {
        try {
            var member = groupMemberMapper.selectByGroupAndUser(groupId, userId);
            if (member != null && member.getNicknameInGroup() != null
                    && !member.getNicknameInGroup().isBlank()) {
                return member.getNicknameInGroup();
            }
        } catch (Exception e) {
            log.error("获取群昵称失败 userId:{}, groupId:{}", userId, groupId, e);
        }
        return null;
    }

    /**
     * 获取用户简要信息
     */
    private Map<String, Object> getUserSimpleInfo(Integer userId) {
        Map<String, Object> info = new HashMap<>();
        try {
            Result<UserSimpleDTO> userResult = socialService.getUserDetail(userId, userId);
            if (userResult.getCode() == 0 && userResult.getData() != null) {
                UserSimpleDTO user = userResult.getData();
                info.put("nickname", user.getNickname());
                info.put("avatar", user.getAvatar());
                info.put("avatarFrame", user.getAvatarFrame());
            }
        } catch (Exception e) {
            log.error("获取用户信息失败 userId:{}", userId, e);
        }
        return info;
    }

    /**
     * 缓存离线消息
     */
    private void cacheOfflineMessage(Integer receiverId, Map<String, Object> message) {
        // 使用Redis存储离线消息
        // 目标用户离线，存入 Redis
        ChatMessageDTO chatMessageDTO = objectMapper.convertValue(message, ChatMessageDTO.class);
        offlineMessageService.saveOfflineMessage(receiverId, chatMessageDTO);
        log.info("缓存离线消息,Redis存储离线消息给用户: {}", receiverId);
    }

    /**
     * 连接关闭后的回调
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        Integer userId = (Integer) session.getAttributes().get("userId");

        if (userId != null) {
            Map<String, WebSocketSession> sessions = userSessions.get(userId);
            if (sessions != null) {
                sessions.remove(session.getId());
                if (sessions.isEmpty()) {
                    // 所有会话都已关闭，用户真正离线
                    userSessions.remove(userId);
                    onlineSessions.remove(userId);
                    lastHeartbeat.remove(userId);
                    userMapper.updateUserOnlineStatus(userId, "offline");
                    broadcastUserStatus(userId, "offline");
                } else {
                    // 仍有其他会话（多标签页），切换到剩余会话之一
                    WebSocketSession remaining = sessions.values().iterator().next();
                    onlineSessions.put(userId, remaining);
                }
            } else {
                // userSessions 中没有记录（异常情况），直接清理
                onlineSessions.remove(userId);
                lastHeartbeat.remove(userId);
            }

            broadcastOnlineCount();

            log.info("用户 {} 断开WebSocket连接，当前在线人数: {}", userId, onlineSessions.size());
        }
    }

    /**
     * 处理群聊消息
     */
    private void handleGroupMessage(Integer senderId, Map<String, Object> payload) throws Exception {
        String groupId = (String) payload.get("groupId");
        String content = (String) payload.get("content");
        String contentType = (String) payload.get("contentType");
        String messageId = (String) payload.get("messageId");

        @SuppressWarnings("unchecked")
        Map<String, Object> extraData = (Map<String, Object>) payload.get("extraData");

        // Persist and validate via service（含敏感词过滤）
        var result = groupChatService.sendGroupMessage(senderId, groupId, content, contentType, messageId, extraData);
        if (result.getCode() != 0) {
            Map<String, Object> errorMsg = new HashMap<>();
            errorMsg.put("type", "error");
            errorMsg.put("message", result.getMsg());
            WebSocketSession senderSession = onlineSessions.get(senderId);
            if (senderSession != null && senderSession.isOpen()) {
                senderSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(errorMsg)));
            }
            return;
        }

        // 使用服务端过滤后的内容广播
        String filteredContent = result.getData() != null ? (String) result.getData().get("content") : content;

        // Build fanout message
        Map<String, Object> messageToSend = new HashMap<>();
        messageToSend.put("type", "group_message");
        messageToSend.put("groupId", groupId);
        messageToSend.put("messageId", messageId);
        messageToSend.put("senderId", senderId);
        messageToSend.put("content", filteredContent);
        messageToSend.put("contentType", contentType);
        messageToSend.put("timestamp", System.currentTimeMillis());
        if (extraData != null) {
            messageToSend.put("extraData", extraData);
        }

        // Get sender info (prefer group-specific nickname)
        Map<String, Object> senderInfo = getUserSimpleInfo(senderId);
        String groupNickname = getGroupNickname(senderId, groupId);
        messageToSend.put("senderName", groupNickname != null ? groupNickname : senderInfo.get("nickname"));
        messageToSend.put("senderAvatar", senderInfo.get("avatar"));
        messageToSend.put("senderAvatarFrame", senderInfo.get("avatarFrame"));

        String messageJson = objectMapper.writeValueAsString(messageToSend);

        // Fanout to all online group members
        List<Integer> memberIds = groupMemberMapper.selectMemberIdsByGroup(groupId);
        for (Integer memberId : memberIds) {
            if (memberId.equals(senderId)) continue;

            WebSocketSession memberSession = onlineSessions.get(memberId);
            if (memberSession != null && memberSession.isOpen()) {
                try {
                    memberSession.sendMessage(new TextMessage(messageJson));
                } catch (Exception e) {
                    log.error("发送群消息给用户 {} 失败", memberId, e);
                }
            } else {
                // Offline — save for later delivery
                offlineMessageService.saveOfflineGroupMessage(memberId, groupId, messageToSend);
            }
        }

        log.info("群消息已发送: sender={}, groupId={}, members={}", senderId, groupId, memberIds.size());
    }

    /**
     * 处理世界聊天消息 — 广播给所有在线用户
     * 当 _broadcastOnly=true 时，消息已通过 REST 接口持久化，此处仅做广播不重复入库
     */
    private void handleWorldMessage(Integer senderId, Map<String, Object> payload) throws Exception {
        String content = (String) payload.get("content");
        String contentType = (String) payload.get("contentType");
        String messageId = (String) payload.get("messageId");
        @SuppressWarnings("unchecked")
        Map<String, Object> extraData = (Map<String, Object>) payload.get("extraData");
        boolean broadcastOnly = Boolean.TRUE.equals(payload.get("_broadcastOnly"));

        if (!broadcastOnly) {
            if (!rateLimitService.checkWorldChatRate(senderId)) {
                Map<String, Object> errorMsg = new HashMap<>();
                errorMsg.put("type", "error");
                errorMsg.put("message", "世界聊天发送过于频繁，请稍后再试");
                WebSocketSession senderSession = onlineSessions.get(senderId);
                if (senderSession != null && senderSession.isOpen()) {
                    senderSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(errorMsg)));
                }
                return;
            }

            // Persist via service（含敏感词过滤）
            Result<Map<String, Object>> sendResult = worldChatService.sendWorldMessage(senderId, content, contentType, messageId, extraData);
            if (sendResult.getCode() != 0) {
                Map<String, Object> errorMsg = new HashMap<>();
                errorMsg.put("type", "error");
                errorMsg.put("message", sendResult.getMsg());
                WebSocketSession senderSession = onlineSessions.get(senderId);
                if (senderSession != null && senderSession.isOpen()) {
                    senderSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(errorMsg)));
                }
                return;
            }
        }

        // Build broadcast message
        Map<String, Object> broadcastMsg = new HashMap<>();
        broadcastMsg.put("type", "world_message");
        broadcastMsg.put("messageId", messageId);
        broadcastMsg.put("senderId", senderId);
        broadcastMsg.put("content", content);
        broadcastMsg.put("contentType", contentType != null ? contentType : "text");
        broadcastMsg.put("extraData", extraData);
        broadcastMsg.put("timestamp", System.currentTimeMillis());

        Map<String, Object> senderInfo = getUserSimpleInfo(senderId);
        broadcastMsg.put("senderName", senderInfo.get("nickname"));
        broadcastMsg.put("senderAvatar", senderInfo.get("avatar"));
        broadcastMsg.put("senderAvatarFrame", senderInfo.get("avatarFrame"));

        String messageJson = objectMapper.writeValueAsString(broadcastMsg);

        // Broadcast to ALL online users
        for (Map.Entry<Integer, WebSocketSession> entry : onlineSessions.entrySet()) {
            try {
                if (entry.getValue().isOpen()) {
                    entry.getValue().sendMessage(new TextMessage(messageJson));
                }
            } catch (Exception e) {
                log.error("发送世界消息给用户 {} 失败", entry.getKey(), e);
            }
        }

        log.info("世界消息已广播: sender={}, broadcastOnly={}, 在线人数={}", senderId, broadcastOnly, onlineSessions.size());
    }

    /**
     * 处理群聊已读回执
     */
    private void handleGroupReadReceipt(Integer readerId, Map<String, Object> payload) throws Exception {
        String groupId = (String) payload.get("groupId");
        String messageId = (String) payload.get("messageId");

        groupChatService.markAsRead(readerId, groupId, messageId);

        Map<String, Object> readReceipt = new HashMap<>();
        readReceipt.put("type", "group_read");
        readReceipt.put("groupId", groupId);
        readReceipt.put("messageId", messageId);
        readReceipt.put("readerId", readerId);
        readReceipt.put("timestamp", System.currentTimeMillis());

        String receiptJson = objectMapper.writeValueAsString(readReceipt);

        // Send read receipt to all online group members
        List<Integer> memberIds = groupMemberMapper.selectMemberIdsByGroup(groupId);
        for (Integer memberId : memberIds) {
            WebSocketSession memberSession = onlineSessions.get(memberId);
            if (memberSession != null && memberSession.isOpen()) {
                try {
                    memberSession.sendMessage(new TextMessage(receiptJson));
                } catch (Exception e) {
                    log.error("发送群已读回执给用户 {} 失败", memberId, e);
                }
            }
        }
    }

    /** 每30秒检查僵死连接 */
    @Scheduled(fixedRate = 30_000)
    public void scheduledCleanup() {
        cleanupStaleSessions();
    }

    /**
     * 发生错误时的回调
     */
    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        Integer userId = (Integer) session.getAttributes().get("userId");
        log.error("WebSocket传输错误 userId:{}", userId, exception);

        if (session.isOpen()) {
            session.close(CloseStatus.SERVER_ERROR);
        }
    }
}