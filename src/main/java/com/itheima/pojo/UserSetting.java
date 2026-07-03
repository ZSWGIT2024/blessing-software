package com.itheima.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户设置实体（隐私设置 + 禁言/封禁详情）
 * 与 user.status 保持联动：禁言/封禁时同步更新 user.status
 */
@Data
public class UserSetting {
    private Long id;

    /** 用户ID（一对一关联 user.id） */
    private Integer userId;

    // ===== 隐私设置 =====
    /** 个人主页可见性: public / friends / private */
    private String profileVisibility;

    /** 动态可见性: public / friends / private */
    private String postVisibility;

    /** 是否接收陌生人私信 */
    private Boolean allowStrangerMessages;

    // ===== 禁言 =====
    /** 禁言状态: none / muted */
    private String muteStatus;

    /** 禁言原因 */
    private String muteReason;

    /** 禁言到期时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime muteEndTime;

    /** 执行禁言的管理员ID */
    private Integer muteSetById;

    // ===== 封禁 =====
    /** 封禁状态: none / banned */
    private String banStatus;

    /** 封禁原因 */
    private String banReason;

    /** 封禁到期时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime banEndTime;

    /** 执行封禁的管理员ID */
    private Integer banSetById;

    // ===== 社交链接 =====
    /** 社交链接（JSON字符串）: {douyin, xiaohongshu, bilibili, libai, other} */
    private String socialLinks;

    /** 社交链接可见性: public / friends / private */
    private String socialLinksVisibility;

    // ===== 时间戳 =====
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    // ===== 辅助方法 =====
    public boolean isMuted() {
        if (!"muted".equals(muteStatus)) return false;
        // null = 永久禁言
        if (muteEndTime == null) return true;
        return muteEndTime.isAfter(LocalDateTime.now());
    }

    public boolean isBanned() {
        if (!"banned".equals(banStatus)) return false;
        // null = 永久封禁
        if (banEndTime == null) return true;
        return banEndTime.isAfter(LocalDateTime.now());
    }
}
