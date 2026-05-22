package com.itheima.service;

import com.itheima.pojo.Result;
import com.itheima.pojo.UserSetting;

public interface UserSettingService {

    /** 获取当前用户的设置（不存在则自动创建默认设置） */
    UserSetting getOrCreate(Integer userId);

    /** 获取其他用户的隐私设置（仅返回隐私相关字段） */
    UserSetting getPrivacyForUser(Integer userId);

    /** 用户保存自己的隐私设置 */
    Result savePrivacy(Integer userId, String profileVisibility, String postVisibility, Boolean allowStrangerMessages);

    /** 管理员设置禁言 */
    Result setMute(Integer adminId, Integer userId, String reason, Integer durationHours);

    /** 管理员设置封禁 */
    Result setBan(Integer adminId, Integer userId, String reason, Integer durationHours);

    /** 管理员解除禁言 */
    Result releaseMute(Integer adminId, Integer userId);

    /** 管理员解除封禁 */
    Result releaseBan(Integer adminId, Integer userId);

    /** 定时任务：自动释放到期的禁言/封禁 */
    void autoReleaseExpired();
}
