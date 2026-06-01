package com.itheima.service.impl;

import com.itheima.common.UserConstant;
import com.itheima.mapper.UserMapper;
import com.itheima.pojo.LoginRecord;
import com.itheima.pojo.Notification;
import com.itheima.pojo.User;
import com.itheima.service.AvatarFrameService;
import com.itheima.service.ExpService;
import com.itheima.service.LoginRecordService;
import com.itheima.service.NotificationService;
import com.itheima.service.UserStatisticsService;
import com.itheima.utils.AdvancedIpLocationUtil;
import com.itheima.utils.BCryptUtil;
import com.itheima.utils.IpLocationUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 异步任务服务
 * 处理登录流程中的非关键操作（密码迁移、经验奖励、统计记录等），
 * 不阻塞登录响应返回
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AsyncTaskService {

    private final UserMapper userMapper;
    private final ExpService expService;
    private final AvatarFrameService frameService;
    private final LoginRecordService loginRecordService;
    private final UserStatisticsService userStatisticsService;
    private final NotificationService notificationService;
    private final AdvancedIpLocationUtil advancedIpLocationUtil;
    private final IpLocationUtil ipLocationUtil;

    /**
     * 异步将MD5密码迁移为BCrypt
     */
    @Async
    public void migratePassword(Integer userId, String rawPassword) {
        try {
            String hashedPassword = BCryptUtil.encode(rawPassword);
            userMapper.updatePwd(userId, hashedPassword);
            log.info("密码已从MD5异步迁移到BCrypt：userId={}", userId);
        } catch (Exception e) {
            log.error("异步密码迁移失败: userId={}", userId, e);
        }
    }

    /**
     * 异步记录每日登录奖励
     */
    @Async
    public void addDailyLoginExp(Integer userId, int loginDays) {
        try {
            expService.addExperience(userId, UserConstant.ExpAction.DAILY_LOGIN,
                    "每日登录奖励，连续登录" + loginDays + "天");
        } catch (Exception e) {
            log.error("异步每日登录奖励失败: userId={}", userId, e);
        }
    }

    /**
     * 异步更新每日登录信息（IP归属地+登录天数+每日奖励）
     * 由DailyLoginService通过Redis SETNX触发，或显式登录后调用
     */
    @Async
    public void updateDailyLoginInfo(Integer userId, String clientIp) {
        try {
            User user = userMapper.findUserById(userId);
            if (user == null) {
                log.warn("更新登录信息失败，用户不存在: userId={}", userId);
                return;
            }

            LocalDateTime now = LocalDateTime.now();
            LocalDate today = LocalDate.now();

            // IP归属地解析（带缓存，在异步线程中执行）
            String location = getFormattedLocation(clientIp);
            user.setLastLoginIp(clientIp);
            user.setLastLoginLocation(location);
            user.setLastLoginTime(now);
            user.setLastActiveTime(now);

            // 计算连续登录天数
            LocalDate lastLoginDate = user.getLastLoginDate();
            if (lastLoginDate == null) {
                user.setLoginDays(1);
            } else {
                LocalDate yesterday = today.minusDays(1);
                if (lastLoginDate.equals(yesterday)) {
                    user.setLoginDays(user.getLoginDays() + 1);
                } else if (!lastLoginDate.equals(today)) {
                    user.setLoginDays(1);
                }
            }

            // 计算累计登录天数
            if (lastLoginDate == null || !lastLoginDate.equals(today)) {
                user.setTotalLoginDays(user.getTotalLoginDays() + 1);
            }
            user.setLastLoginDate(today);

            userMapper.updateLoginInfo(user);

            // 发放每日登录经验奖励
            addDailyLoginExp(userId, user.getLoginDays());

            log.info("每日登录信息更新完成: userId={}, loginDays={}, totalLoginDays={}, location={}",
                    userId, user.getLoginDays(), user.getTotalLoginDays(), location);
        } catch (Exception e) {
            log.error("异步更新每日登录信息失败: userId={}", userId, e);
        }
    }

    /**
     * 异步持久化登录信息到DB（显式登录后调用，loginDays已计算好）
     */
    @Async
    public void persistLoginInfo(User user) {
        try {
            userMapper.updateLoginInfo(user);
            log.info("登录信息已异步持久化: userId={}", user.getId());
        } catch (Exception e) {
            log.error("异步持久化登录信息失败: userId={}", user.getId(), e);
        }
    }

    /**
     * 为新注册用户解锁头像框
     */
    @Async
    public void unlockDefaultFrames(Integer userId) {
        try {
            frameService.unlockFrameForUser(userId, 1);
            frameService.unlockFrameForUser(userId, 9);
        } catch (Exception e) {
            log.error("异步解锁默认头像框失败: userId={}", userId, e);
        }
    }

    /** 异步保存登录记录 */
    @Async
    public void saveLoginRecord(LoginRecord record) {
        try {
            loginRecordService.save(record);
        } catch (Exception e) {
            log.debug("异步保存登录记录失败", e);
        }
    }

    /** 异步记录登录统计事件 */
    @Async
    public void recordLoginEvent(Integer userId, Map<String, Object> loginData) {
        try {
            userStatisticsService.recordLoginEvent(userId, loginData);
        } catch (Exception e) {
            log.debug("异步记录登录事件失败", e);
        }
    }

    /** 异步发放主动点赞奖励（经验+电力，统一由 addExperience 处理） */
    @Async
    public void processLikeReward(Integer userId) {
        try {
            expService.addExperience(userId, UserConstant.ExpAction.LIKE_SENDED, "主动点赞");
        } catch (Exception e) {
            log.debug("发放点赞奖励失败: userId={}", userId, e);
        }
    }

    /** 异步记录注册统计事件 */
    @Async
    public void recordRegisterEvent(Integer userId, Map<String, Object> registerData) {
        try {
            userStatisticsService.recordRegisterEvent(userId, registerData);
        } catch (Exception e) {
            log.debug("异步记录注册事件失败", e);
        }
    }

    /**
     * 异步处理审核奖励：管理员审核通过后发电力+通知，审核拒绝后仅发通知
     * 同一用户的多个作品合并为一条通知
     * @param userId      作品作者ID
     * @param mediaIds    审核的作品ID列表
     * @param status      新状态(active/hidden)
     * @param message     附加消息
     * @param source      数据来源(user_media/submit_media)
     */
    @Async
    public void processReviewReward(Integer userId, List<Integer> mediaIds, String status, String message, String source) {
        try {
            if ("active".equals(status)) {
                int coinPerItem = UserConstant.CoinAction.getBaseCoin(UserConstant.ExpAction.UPLOAD);
                int totalCoins = 0;

                // 逐个发放经验+电力（addExperience 统一处理，自动受每日上限约束）
                for (Integer mediaId : mediaIds) {
                    Map<String, Object> reward = expService.addExperience(userId, UserConstant.ExpAction.UPLOAD,
                            "管理员审核通过作品ID:" + mediaId);
                    if (Boolean.TRUE.equals(reward.get("success"))) {
                        Object coin = reward.get("coinAdded");
                        if (coin instanceof Number) totalCoins += ((Number) coin).intValue();
                    }
                }

                // 发送审核通过通知
                String content = "您有 " + mediaIds.size() + " 个作品通过了审核，获得 " + totalCoins + "⚡️ 电力";
                if (message != null && !message.isEmpty()) content += "（审核备注：" + message + "）";
                sendReviewNotification(userId, "审核通过", content, totalCoins, status, source);

                log.info("审核奖励已发放: userId={}, mediaCount={}, coins={}", userId, mediaIds.size(), totalCoins);
            } else if ("hidden".equals(status)) {
                String content = "您有 " + mediaIds.size() + " 个作品未通过审核";
                if (message != null && !message.isEmpty()) content += "，原因：" + message;
                sendReviewNotification(userId, "审核未通过", content, 0, status, source);
                log.info("审核拒绝通知已发送: userId={}, mediaCount={}", userId, mediaIds.size());
            }
        } catch (Exception e) {
            log.error("处理审核奖励失败: userId={}", userId, e);
        }
    }

    private void sendReviewNotification(Integer userId, String title, String content, int coins, String status, String source) {
        try {
            Notification notification = new Notification();
            notification.setUserId(userId);
            notification.setType("system");
            notification.setTitle(title);
            notification.setContent(content);
            notification.setRelatedType(source);
            // 附加数据
            Map<String, Object> extra = new HashMap<>();
            extra.put("coins", coins);
            extra.put("status", status);
            try {
                notification.setData(new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(extra));
            } catch (Exception ignored) {}
            notificationService.sendNotification(notification);
        } catch (Exception e) {
            log.error("发送审核通知失败: userId={}", userId, e);
        }
    }

    // ==================== 私有辅助方法 ====================

    private String getFormattedLocation(String clientIp) {
        try {
            Map<String, String> locationInfo = advancedIpLocationUtil.getDetailedLocation(clientIp);
            String country = locationInfo.getOrDefault("country", "未知");
            String region = locationInfo.getOrDefault("region", "未知");
            String city = locationInfo.getOrDefault("city", "未知");

            if ("中国".equals(country)) {
                if (region.equals(city) || (city != null && city.contains("市辖区"))) {
                    return "未知".equals(region) ? ipLocationUtil.getLocation(clientIp) : region;
                }
                return region + "·" + city;
            } else if (!"未知".equals(country)) {
                return country;
            }
        } catch (Exception e) {
            log.debug("获取位置信息失败", e);
        }
        return ipLocationUtil.getLocation(clientIp);
    }
}
