package com.itheima.controller;

import com.itheima.annotation.RequireAdmin;
import com.itheima.pojo.Result;
import com.itheima.pojo.UserSetting;
import com.itheima.service.UserSettingService;
import com.itheima.utils.ThreadLocalUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/user/setting")
@RequiredArgsConstructor
public class UserSettingController {

    private final UserSettingService userSettingService;

    /** 获取当前用户的设置 */
    @GetMapping
    public Result<UserSetting> getMySettings() {
        Integer userId = ThreadLocalUtil.getUserId();
        return Result.success(userSettingService.getOrCreate(userId));
    }

    /** 获取其他用户的隐私设置（仅隐私字段） */
    @GetMapping("/privacy/{userId}")
    public Result<UserSetting> getUserPrivacy(@PathVariable Integer userId) {
        return Result.success(userSettingService.getPrivacyForUser(userId));
    }

    /** 保存隐私设置 */
    @PutMapping("/privacy")
    public Result savePrivacy(@RequestBody Map<String, Object> params) {
        Integer userId = ThreadLocalUtil.getUserId();
        String profileVisibility = (String) params.get("profileVisibility");
        String postVisibility = (String) params.get("postVisibility");
        Boolean allowStrangerMessages = params.get("allowStrangerMessages") != null
                ? (Boolean) params.get("allowStrangerMessages") : null;
        String socialLinksVisibility = (String) params.get("socialLinksVisibility");
        return userSettingService.savePrivacy(userId, profileVisibility, postVisibility,
                allowStrangerMessages, socialLinksVisibility);
    }

    /** 保存社交链接 */
    @PutMapping("/social-links")
    public Result saveSocialLinks(@RequestBody Map<String, Object> params) {
        Integer userId = ThreadLocalUtil.getUserId();
        String socialLinks = (String) params.get("socialLinks");
        String visibility = (String) params.get("socialLinksVisibility");
        return userSettingService.saveSocialLinks(userId, socialLinks, visibility);
    }

    /** 获取指定用户的社交链接（带隐私校验，未登录也可访问公开链接） */
    @GetMapping("/social-links/{userId}")
    public Result<UserSetting> getSocialLinks(@PathVariable Integer userId) {
        Integer viewerId = ThreadLocalUtil.getUserId();
        UserSetting result = userSettingService.getSocialLinksForUser(viewerId, userId);
        return Result.success(result);
    }

    /** 管理员设置禁言 */
    @RequireAdmin
    @PostMapping("/admin/mute/{userId}")
    public Result setMute(@PathVariable Integer userId, @RequestBody Map<String, Object> params) {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer adminId = (Integer) claims.get("id");
        String reason = (String) params.get("reason");
        Integer durationHours = params.get("durationHours") != null
                ? ((Number) params.get("durationHours")).intValue() : 24;
        return userSettingService.setMute(adminId, userId, reason, durationHours);
    }

    /** 管理员设置封禁 */
    @RequireAdmin
    @PostMapping("/admin/ban/{userId}")
    public Result setBan(@PathVariable Integer userId, @RequestBody Map<String, Object> params) {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer adminId = (Integer) claims.get("id");
        String reason = (String) params.get("reason");
        Integer durationHours = params.get("durationHours") != null
                ? ((Number) params.get("durationHours")).intValue() : null;
        return userSettingService.setBan(adminId, userId, reason, durationHours);
    }

    /** 管理员解除禁言 */
    @RequireAdmin
    @DeleteMapping("/admin/mute/{userId}")
    public Result releaseMute(@PathVariable Integer userId) {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer adminId = (Integer) claims.get("id");
        return userSettingService.releaseMute(adminId, userId);
    }

    /** 管理员解除封禁 */
    @RequireAdmin
    @DeleteMapping("/admin/ban/{userId}")
    public Result releaseBan(@PathVariable Integer userId) {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer adminId = (Integer) claims.get("id");
        return userSettingService.releaseBan(adminId, userId);
    }
}
