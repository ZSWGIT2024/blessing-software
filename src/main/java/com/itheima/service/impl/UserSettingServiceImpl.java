package com.itheima.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itheima.mapper.FriendRelationMapper;
import com.itheima.mapper.UserMapper;
import com.itheima.mapper.UserSettingMapper;
import com.itheima.pojo.Notification;
import com.itheima.pojo.Result;
import com.itheima.pojo.User;
import com.itheima.pojo.UserSetting;
import com.itheima.service.NotificationService;
import com.itheima.service.UserSettingService;
import com.itheima.utils.JwtTokenService;
import com.itheima.websocket.ChatWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserSettingServiceImpl implements UserSettingService {

    private final UserSettingMapper userSettingMapper;
    private final UserMapper userMapper;
    private final FriendRelationMapper friendRelationMapper;
    private final NotificationService notificationService;
    private final JwtTokenService jwtTokenService;
    private final ChatWebSocketHandler chatWebSocketHandler;
    private final ObjectMapper objectMapper;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public UserSetting getOrCreate(Integer userId) {
        UserSetting setting = userSettingMapper.selectByUserId(userId);
        if (setting == null) {
            setting = new UserSetting();
            setting.setUserId(userId);
            setting.setProfileVisibility("public");
            setting.setPostVisibility("public");
            setting.setSocialLinksVisibility("public");
            setting.setAllowStrangerMessages(true);
            setting.setMuteStatus("none");
            setting.setBanStatus("none");
            userSettingMapper.insert(setting);
        }
        return setting;
    }

    @Override
    public UserSetting getPrivacyForUser(Integer userId) {
        return userSettingMapper.selectByUserId(userId);
    }

    @Override
    @Transactional
    public Result savePrivacy(Integer userId, String profileVisibility, String postVisibility,
                              Boolean allowStrangerMessages, String socialLinksVisibility) {
        UserSetting setting = userSettingMapper.selectByUserId(userId);
        if (setting == null) {
            setting = new UserSetting();
            setting.setUserId(userId);
            setting.setProfileVisibility(profileVisibility != null ? profileVisibility : "public");
            setting.setPostVisibility(postVisibility != null ? postVisibility : "public");
            setting.setAllowStrangerMessages(allowStrangerMessages != null ? allowStrangerMessages : true);
            setting.setSocialLinksVisibility(socialLinksVisibility != null ? socialLinksVisibility : "public");
            setting.setMuteStatus("none");
            setting.setBanStatus("none");
            userSettingMapper.insert(setting);
        } else {
            setting.setProfileVisibility(profileVisibility != null ? profileVisibility : setting.getProfileVisibility());
            setting.setPostVisibility(postVisibility != null ? postVisibility : setting.getPostVisibility());
            setting.setAllowStrangerMessages(allowStrangerMessages != null ? allowStrangerMessages : setting.getAllowStrangerMessages());
            if (socialLinksVisibility != null) {
                setting.setSocialLinksVisibility(socialLinksVisibility);
            }
            userSettingMapper.updatePrivacySettings(setting);
        }
        return Result.success("隐私设置已保存");
    }

    @Override
    @Transactional
    public Result saveSocialLinks(Integer userId, String socialLinks, String visibility) {
        UserSetting setting = userSettingMapper.selectByUserId(userId);
        if (setting == null) {
            setting = new UserSetting();
            setting.setUserId(userId);
            setting.setProfileVisibility("public");
            setting.setPostVisibility("public");
            setting.setAllowStrangerMessages(true);
            setting.setMuteStatus("none");
            setting.setBanStatus("none");
            setting.setSocialLinks(socialLinks);
            setting.setSocialLinksVisibility(visibility != null ? visibility : "public");
            userSettingMapper.insert(setting);
        } else {
            setting.setSocialLinks(socialLinks);
            setting.setSocialLinksVisibility(visibility != null ? visibility : setting.getSocialLinksVisibility());
            userSettingMapper.updateSocialLinks(setting);
        }
        return Result.success("社交链接已保存");
    }

    @Override
    public UserSetting getSocialLinksForUser(Integer viewerId, Integer targetUserId) {
        UserSetting setting = userSettingMapper.selectByUserId(targetUserId);
        if (setting == null) return null;

        // 本人可看全部
        if (viewerId != null && viewerId.equals(targetUserId)) return setting;

        String vis = setting.getSocialLinksVisibility();
        if ("private".equals(vis)) {
            UserSetting empty = new UserSetting();
            empty.setSocialLinks(null);
            return empty;
        }
        if ("friends".equals(vis)) {
            boolean isFriend = checkIsFriend(viewerId, targetUserId);
            if (!isFriend) {
                UserSetting empty = new UserSetting();
                empty.setSocialLinks(null);
                return empty;
            }
        }
        return setting;
    }

    /** 检查是否为好友关系 */
    private boolean checkIsFriend(Integer userId, Integer targetUserId) {
        if (userId == null || targetUserId == null) return false;
        try {
            return friendRelationMapper.isFriend(userId, targetUserId) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    @Transactional
    public Result setMute(Integer adminId, Integer userId, String reason, Integer durationHours) {
        User user = userMapper.findUserById(userId);
        if (user == null) return Result.error("用户不存在");
        if (user.isAdmin()) return Result.error("不能禁言管理员");

        UserSetting setting = getOrCreate(userId);
        LocalDateTime endTime = LocalDateTime.now().plusHours(durationHours);

        setting.setMuteStatus("muted");
        setting.setMuteReason(reason);
        setting.setMuteEndTime(endTime);
        setting.setMuteSetById(adminId);
        userSettingMapper.updateMuteInfo(setting);

        // 同步更新 user.status
        userMapper.updateStatus(userId, "muted");

        // 发送通知（含结构化数据）
        Map<String, Object> extra = new HashMap<>();
        extra.put("endTime", endTime.format(FMT));
        extra.put("reason", reason != null ? reason : "违规行为");
        extra.put("durationHours", durationHours);
        sendNotification(userId, "mute", "您已被禁言",
                "您因「" + (reason != null ? reason : "违规行为") + "」被禁言至 " + endTime.format(FMT),
                null, extra);

        log.info("管理员 {} 禁言用户 {} 至 {}", adminId, userId, endTime.format(FMT));
        return Result.success("禁言成功，到期时间: " + endTime.format(FMT));
    }

    @Override
    @Transactional
    public Result setBan(Integer adminId, Integer userId, String reason, Integer durationHours) {
        User user = userMapper.findUserById(userId);
        if (user == null) return Result.error("用户不存在");
        if (user.isAdmin()) return Result.error("不能封禁管理员");

        UserSetting setting = getOrCreate(userId);
        LocalDateTime endTime = durationHours != null && durationHours > 0
                ? LocalDateTime.now().plusHours(durationHours) : null;

        setting.setBanStatus("banned");
        setting.setBanReason(reason);
        setting.setBanEndTime(endTime);
        setting.setBanSetById(adminId);
        userSettingMapper.updateBanInfo(setting);

        // 同步更新 user.status
        userMapper.updateStatus(userId, "banned");

        // 强制下线：递增 Token 版本使所有现有 Token 失效
        try {
            jwtTokenService.incrementTokenVersion(userId);
            jwtTokenService.revokeRefreshToken(userId);
            log.info("已失效用户 {} 的所有Token", userId);
        } catch (Exception e) {
            log.error("失效用户Token失败 userId:{}", userId, e);
        }

        // 强制断开 WebSocket 连接
        try {
            chatWebSocketHandler.kickUser(userId, "您的账号已被封禁" +
                    (reason != null ? "：" + reason : ""));
        } catch (Exception e) {
            log.error("踢出用户WebSocket连接失败 userId:{}", userId, e);
        }

        String durationStr = endTime != null ? "至 " + endTime.format(FMT) : "（永久）";

        // 发送通知（含结构化数据）
        Map<String, Object> extra = new HashMap<>();
        extra.put("endTime", endTime != null ? endTime.format(FMT) : "永久");
        extra.put("reason", reason != null ? reason : "违规行为");
        extra.put("permanent", endTime == null);
        if (durationHours != null) extra.put("durationHours", durationHours);
        sendNotification(userId, "ban", "您已被封禁",
                "您因「" + (reason != null ? reason : "违规行为") + "」被封禁" + durationStr,
                null, extra);

        log.info("管理员 {} 封禁用户 {} {}", adminId, userId, durationStr);
        return Result.success("封禁成功" + (endTime != null ? "，到期时间: " + endTime.format(FMT) : "（永久）"));
    }

    @Override
    @Transactional
    public Result releaseMute(Integer adminId, Integer userId) {
        UserSetting setting = userSettingMapper.selectByUserId(userId);
        if (setting == null) return Result.error("用户设置不存在");

        userSettingMapper.releaseMute(setting.getId());

        // 如果没有封禁，恢复 user.status 为 active
        if (!"banned".equals(setting.getBanStatus())) {
            userMapper.updateStatus(userId, "active");
        }

        sendNotification(userId, "system", "禁言已解除", "您的禁言已被管理员解除", null);
        log.info("管理员 {} 解除用户 {} 的禁言", adminId, userId);
        return Result.success("禁言已解除");
    }

    @Override
    @Transactional
    public Result releaseBan(Integer adminId, Integer userId) {
        UserSetting setting = userSettingMapper.selectByUserId(userId);
        if (setting == null) return Result.error("用户设置不存在");

        userSettingMapper.releaseBan(setting.getId());

        // 如果没有禁言，恢复 user.status 为 active
        if (!"muted".equals(setting.getMuteStatus())) {
            userMapper.updateStatus(userId, "active");
        }

        // 递增Token版本，使用户需要重新登录获取新的正常状态Token
        try {
            jwtTokenService.incrementTokenVersion(userId);
        } catch (Exception e) {
            log.error("更新用户Token版本失败 userId:{}", userId, e);
        }

        sendNotification(userId, "system", "封禁已解除", "您的封禁已被管理员解除", null);
        log.info("管理员 {} 解除用户 {} 的封禁", adminId, userId);
        return Result.success("封禁已解除");
    }

    @Override
    @Transactional
    @Scheduled(fixedRate = 60000) // 每分钟检查一次
    public void autoReleaseExpired() {
        try {
            List<UserSetting> expiredList = userSettingMapper.selectExpiredBans();
            for (UserSetting setting : expiredList) {
                boolean released = false;
                LocalDateTime now = LocalDateTime.now();

                if ("muted".equals(setting.getMuteStatus()) && setting.getMuteEndTime() != null
                        && setting.getMuteEndTime().isBefore(now)) {
                    userSettingMapper.releaseMute(setting.getId());
                    released = true;
                    log.info("自动解除禁言: userId={}", setting.getUserId());
                }

                if ("banned".equals(setting.getBanStatus()) && setting.getBanEndTime() != null
                        && setting.getBanEndTime().isBefore(now)) {
                    userSettingMapper.releaseBan(setting.getId());
                    released = true;
                    log.info("自动解除封禁: userId={}", setting.getUserId());
                }

                if (released) {
                    // 恢复 user.status 为 active
                    UserSetting updated = userSettingMapper.selectByUserId(setting.getUserId());
                    if (!"muted".equals(updated.getMuteStatus()) && !"banned".equals(updated.getBanStatus())) {
                        userMapper.updateStatus(setting.getUserId(), "active");
                    }
                    sendNotification(setting.getUserId(), "system", "限制已自动解除",
                            "您的账号限制已到期自动解除，请遵守社区规范。", null);
                }
            }
        } catch (Exception e) {
            log.error("自动释放禁言/封禁失败", e);
        }
    }

    private void sendNotification(Integer userId, String type, String title, String content, Integer relatedId) {
        sendNotification(userId, type, title, content, relatedId, null);
    }

    private void sendNotification(Integer userId, String type, String title, String content, Integer relatedId,
                                   Map<String, Object> extraData) {
        try {
            Notification notification = new Notification();
            notification.setUserId(userId);
            notification.setType(type);
            notification.setTitle(title);
            notification.setContent(content);
            notification.setRelatedId(relatedId);
            notification.setRelatedType("system");
            if (extraData != null && !extraData.isEmpty()) {
                notification.setData(objectMapper.writeValueAsString(extraData));
            }
            notificationService.sendNotification(notification);
        } catch (Exception e) {
            log.error("发送通知失败: userId={}, type={}", userId, type, e);
        }
    }
}
