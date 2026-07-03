package com.itheima.controller;

import com.itheima.annotation.RequireAdmin;
import com.itheima.common.UserConstant;
import com.itheima.mapper.UserSettingMapper;
import com.itheima.pojo.Notification;
import com.itheima.pojo.Result;
import com.itheima.pojo.User;
import com.itheima.pojo.UserSetting;
import com.itheima.service.NotificationService;
import com.itheima.service.impl.LoginSecurityService;
import com.itheima.service.UserService;
import com.itheima.utils.JwtTokenService;
import com.itheima.utils.ThreadLocalUtil;
import com.itheima.websocket.ChatWebSocketHandler;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/admin/user")
@Validated
@RequiredArgsConstructor
public class UserAdminController {

    private final UserService userService;
    private final LoginSecurityService loginSecurityService;
    private final NotificationService notificationService;
    private final JwtTokenService jwtTokenService;
    private final ChatWebSocketHandler chatWebSocketHandler;
    private final UserSettingMapper userSettingMapper;

    // 优化getUserList方法：
    @RequireAdmin
    @GetMapping("/list")
    public Result<Map<String, Object>> getUserList(
            @RequestParam(defaultValue = "1", name = "page") @Min(1) Integer page,
            @RequestParam(defaultValue = "20", name = "size") @Min(1) @Max(100) Integer size,
            @RequestParam(required = false, name = "keyword") String keyword,
            @RequestParam(required = false, name = "vipType") Integer vipType,
            @RequestParam(required = false, name = "status") String status,
            @RequestParam(required = false, name = "minLevel") Integer minLevel,
            @RequestParam(required = false, name = "maxLevel") Integer maxLevel) {

        Map<String, Object> filters = new HashMap<>();
        filters.put("keyword", keyword);
        filters.put("vipType", vipType);
        filters.put("status", status);
        filters.put("minLevel", minLevel);
        filters.put("maxLevel", maxLevel);

        Map<String, Object> result = userService.getUserList(page, size, filters);
        return Result.success(result);
    }

    /**
     * 获取用户详情（管理员视角）
     */
    @RequireAdmin
    @GetMapping("/detail/{id}")
    public Result<User> getUserDetail(@PathVariable("id") Integer id) {
        User user = userService.findUserById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        return Result.success(user);
    }

    /**
     * 封禁/解封用户
     */
    @RequireAdmin
    @PatchMapping("/status/{id}")
    public Result<String> updateUserStatus(
            @PathVariable("id") Integer id,
            @RequestParam("status") @NotNull String status) {

        // 验证状态参数
        if (!UserConstant.STATUS_ACTIVE.equals(status) &&
                !UserConstant.STATUS_BANNED.equals(status)) {
            return Result.error("状态参数无效");
        }

        // 检查用户是否存在
        User user = userService.findUserById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 不能修改管理员状态
        if (user.isAdmin()) {
            return Result.error("不能修改管理员状态");
        }

        // 更新用户状态
        boolean success = userService.updateUserStatus(id, status);
        if (success) {
            if (UserConstant.STATUS_BANNED.equals(status)) {
                // 同步更新 UserSetting 封禁信息（永久封禁，无到期时间）
                syncUserSettingBan(id, null);
                // 强制下线
                try {
                    jwtTokenService.incrementTokenVersion(id);
                    jwtTokenService.revokeRefreshToken(id);
                    chatWebSocketHandler.kickUser(id, "您的账号已被管理员封禁");
                } catch (Exception e) {
                    log.error("封禁后强制下线失败 userId:{}", id, e);
                }
                sendAdminNotify(id, "您已被封禁", "您的账号已被管理员封禁（永久），如需解封请联系管理员");
            } else if (UserConstant.STATUS_ACTIVE.equals(status)) {
                // 解封时同步更新 UserSetting
                syncUserSettingUnban(id);
                sendAdminNotify(id, "封禁已解除", "您的账号封禁已被管理员解除");
            }
            log.info("管理员更新用户状态: 用户ID={}, 新状态={}", id, status);
            return Result.success("状态更新成功");
        } else {
            return Result.error("状态更新失败");
        }
    }

    /**
     * 更新用户VIP信息
     */
    @RequireAdmin
    @PostMapping("/vip/{id}")
    public Result<String> updateUserVip(
            @PathVariable("id") Integer id,
            @RequestParam("vipType") @Min(0) @Max(4) Integer vipType,
            @RequestParam(required = false, name = "days") Integer days) {

        User user = userService.findUserById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        LocalDateTime expireTime = null;

        // 计算VIP过期时间
        if (vipType != null && vipType > 0) {
            if (UserConstant.VIP_TYPE_LIFETIME.equals(vipType)) {
                // 终身VIP，设置很远的未来时间
                expireTime = LocalDateTime.now().plusYears(100);
            } else if (days != null && days > 0) {
                // 设置指定天数
                expireTime = LocalDateTime.now().plusDays(days);
            } else {
                // 默认时长
                expireTime = LocalDateTime.now().plusMonths(
                        switch (vipType) {
                            case 1 -> 1;   // 月度VIP
                            case 2 -> 3;   // 季度VIP
                            case 3 -> 12;  // 年度VIP
                            default -> 1;
                        }
                );
            }
        } else {
            // 取消VIP
            expireTime = null;
        }

        boolean success = userService.updateUserVip(id, vipType, expireTime);
        if (success) {
            log.info("管理员更新用户VIP: 用户ID={}, VIP类型={}, 过期时间={}",
                    id, vipType, expireTime);

            String message = vipType > 0 ?
                    String.format("VIP设置成功，类型: %s", getVipTypeName(vipType)) :
                    "VIP已取消";
            sendAdminNotify(id, "VIP变更", message);
            return Result.success(message);
        } else {
            return Result.error("VIP更新失败");
        }
    }

    /**
     * 调整用户电力
     */
    @RequireAdmin
    @PostMapping("/coins/{id}")
    public Result<String> updateUserCoins(
            @PathVariable("id") Integer id,
            @RequestParam("amount") Integer amount,
            @RequestParam(required = false, name = "reason") String reason) {

        User user = userService.findUserById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        int newBalance = user.getCoinBalance() + amount;
        if (newBalance < 0) {
            return Result.error("电力不能为负数");
        }

        boolean success = userService.updateCoinBalance(id, newBalance);
        if (success) {
            log.info("管理员调整用户电力: 用户ID={}, 调整={}, 新余额={}, 原因={}",
                    id, amount, newBalance, reason);
            String msg = String.format("电力调整成功，新余额: %d", newBalance);
            String reasonText = reason != null && !reason.isBlank() ? "，原因：" + reason : "";
            sendAdminNotify(id, "电力变更",
                    String.format("管理员调整了您的电力 %+d⚡️，当前余额 %d⚡️%s", amount, newBalance, reasonText));
            return Result.success(msg);
        } else {
            return Result.error("电力调整失败");
        }
    }

    /**
     * 修改用户等级
     */
    @RequireAdmin
    @PostMapping("/level/{id}")
    public Result<String> updateUserLevel(
            @PathVariable("id") Integer id,
            @RequestParam("level") @Min(1) Integer level,
            @RequestParam(defaultValue = "0", name = "exp") Long exp) {

        User user = userService.findUserById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 计算下一级所需经验
        Long nextLevelExp = UserConstant.getNextLevelRequiredExp(level);

        boolean success = userService.updateUserLevel(id, level, exp, nextLevelExp);
        if (success) {
            log.info("管理员修改用户等级: 用户ID={}, 新等级={}, 新经验={}", id, level, exp);
            sendAdminNotify(id, "等级变更",
                    String.format("管理员将您的等级调整为 Lv.%d，经验值调整为 %d", level, exp));
            return Result.success(String.format("等级修改成功，当前等级: %d", level));
        } else {
            return Result.error("等级修改失败");
        }
    }

    /**
     * 搜索用户
     */
    @RequireAdmin
    @GetMapping("/search")
    public Result<List<User>> searchUsers(String keyword) {

        if (keyword == null || keyword.isEmpty()) {
            return Result.error("请输入搜索关键词");
        }

        List<User> users = userService.searchUsers(keyword);
        if (users != null) {
            return Result.success(users);
        } else {
            return Result.error("未查询到相关用户，请重新输入");
        }
    }

    /**
     * 解锁账户
     */
    @RequireAdmin
    @PostMapping("/unlock/{id}")
    public Result<String> unlockUser(@PathVariable("id") Integer id) {
        User user = userService.findUserById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        loginSecurityService.unlockAccount(user.getPhone());
        log.info("管理员解锁用户账户: 用户ID={}", id);
        return Result.success("账户已解锁");
    }

    /**
     * 获取用户统计信息
     */
    @RequireAdmin
    @GetMapping("/stats")
    public Result<Map<String, Object>> getUserStats() {
        Map<String, Object> stats = userService.getUserStatistics();
        return Result.success(stats);
    }

    /**
     * 获取VIP类型名称
     */
    private String getVipTypeName(Integer vipType) {
        return switch (vipType) {
            case 0 -> "非VIP";
            case 1 -> "月度VIP";
            case 2 -> "季度VIP";
            case 3 -> "年度VIP";
            case 4 -> "终身VIP";
            default -> "未知";
        };
    }

    /** 同步封禁状态到 UserSetting */
    private void syncUserSettingBan(Integer userId, LocalDateTime endTime) {
        try {
            UserSetting setting = userSettingMapper.selectByUserId(userId);
            if (setting == null) {
                setting = new UserSetting();
                setting.setUserId(userId);
                setting.setProfileVisibility("public");
                setting.setPostVisibility("public");
                setting.setSocialLinksVisibility("public");
                setting.setAllowStrangerMessages(true);
                setting.setMuteStatus("none");
                setting.setBanStatus("banned");
                setting.setBanEndTime(endTime);
                userSettingMapper.insert(setting);
            } else {
                setting.setBanStatus("banned");
                setting.setBanEndTime(endTime);
                userSettingMapper.updateBanInfo(setting);
            }
        } catch (Exception e) {
            log.error("同步UserSetting封禁信息失败 userId:{}", userId, e);
        }
    }

    /** 同步解封状态到 UserSetting */
    private void syncUserSettingUnban(Integer userId) {
        try {
            UserSetting setting = userSettingMapper.selectByUserId(userId);
            if (setting != null && "banned".equals(setting.getBanStatus())) {
                userSettingMapper.releaseBan(setting.getId());
            }
        } catch (Exception e) {
            log.error("同步UserSetting解封失败 userId:{}", userId, e);
        }
    }

    /** 向目标用户发送系统通知 */
    private void sendAdminNotify(Integer userId, String title, String content) {
        try {
            Notification n = new Notification();
            n.setUserId(userId);
            n.setType("system");
            n.setTitle(title);
            n.setContent(content);
            n.setRelatedType("admin");
            notificationService.sendNotification(n);
        } catch (Exception e) {
            log.error("发送管理通知失败: userId={}", userId, e);
        }
    }
}
