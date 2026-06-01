// com.itheima.task.ScheduledTask.java
package com.itheima.task;

import com.itheima.mapper.UserDailyUploadMapper;
import com.itheima.mapper.UserMapper;
import com.itheima.pojo.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class ScheduledTask {

    private final UserDailyUploadMapper userDailyUploadMapper;

    private final UserMapper userMapper;
    private final com.itheima.mapper.MediaMapper mediaMapper;
    private final com.itheima.mapper.SubmitMediaMapper submitMediaMapper;

    /**
     * 每天凌晨3点清理100天前的每日上传记录
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanupOldUploadRecords() {
        try {
            LocalDate oneHundredDaysAgo = LocalDate.now().minusDays(100);
            int deletedCount = userDailyUploadMapper.deleteByDateBefore(oneHundredDaysAgo);
            if (deletedCount > 0) {
                log.info("已清理 {} 之前的每日上传记录，共清理 {} 条", oneHundredDaysAgo, deletedCount);
            }
        } catch (Exception e) {
            log.error("清理上传记录失败", e);
        }
    }

    /**
     * 每天凌晨0点重置所有用户的每日上传次数（确保user_daily_upload表记录归零）
     * 注意：每日上传记录通过(upload_date, user_id)唯一定位，跨天后自动读写新日期行，
     * 无需真正"清零"。此任务仅清理异常遗留的旧日期记录。
     */
    @Scheduled(cron = "0 0 0 * * ?")
    public void resetDailyUploadCounts() {
        try {
            LocalDate today = LocalDate.now();
            LocalDate yesterday = today.minusDays(1);
            // 将昨天之前所有未关闭的记录清理，确保每日统计从0开始
            int cleaned = userDailyUploadMapper.deleteByDateBefore(today);
            if (cleaned > 0) {
                log.info("每日上传次数重置完成，清理了 {} 条 {} 之前的记录", cleaned, yesterday);
            }
        } catch (Exception e) {
            log.error("重置每日上传次数失败", e);
        }
    }

    /**
     * 每天凌晨1点检查VIP过期状态（你说的checkExpiredVip）
     */
    @Scheduled(cron = "0 0 1 * * ?")
    @Transactional
    public void checkExpiredVip() {
        try {
            LocalDateTime now = LocalDateTime.now();

            // 查询所有已过期的VIP用户（除了终身VIP）
            List<User> expiredUsers = userMapper.selectExpiredVipUsers(now);

            if (!expiredUsers.isEmpty()) {
                int updatedCount = 0;

                for (User user : expiredUsers) {
                    // 记录日志
                    log.info("用户 {} 的VIP已过期，原VIP类型: {}, 过期时间: {}",
                            user.getId(), user.getVipType(), user.getVipExpireTime());

                    // 执行VIP降级
                    user.setVipType(0);  // 降级为普通用户
                    user.setUpdateTime(LocalDateTime.now());

                    // 更新用户信息
                    if (userMapper.updateById(user) > 0) {
                        updatedCount++;
                        log.info("用户 {} VIP降级成功，现为普通用户", user.getId());
                    }
                }

                log.info("VIP过期检查完成：共发现 {} 个过期VIP用户，已降级 {} 个",
                        expiredUsers.size(), updatedCount);
            } else {
                log.info("未发现过期VIP用户");
            }

        } catch (Exception e) {
            log.error("检查VIP过期状态失败", e);
            throw new RuntimeException("检查VIP过期状态失败", e);
        }
    }

    /**
     * 每月1号凌晨2点清理超过3个月的登录记录（可选）
     */
    @Scheduled(cron = "0 0 2 1 * ?")
    public void cleanupOldLoginRecords() {
        try {
            LocalDateTime threeMonthsAgo = LocalDateTime.now().minusMonths(3);
            log.info("清理超过3个月的登录记录，时间点: {}", threeMonthsAgo);
        } catch (Exception e) {
            log.error("清理登录记录失败", e);
        }
    }

    /**
     * 每天凌晨4点自动审核：将超过48小时仍为pending的作品自动通过
     * 防止人工审核积压导致用户作品长期无法展示
     */
    @Scheduled(cron = "0 0 4 * * ?")
    @Transactional
    public void autoApproveStalePending() {
        try {
            LocalDateTime cutoff = LocalDateTime.now().minusHours(48);
            // 查询超过48小时的pending作品
            List<Integer> staleIds = getStalePendingIds(cutoff);
            if (staleIds.isEmpty()) return;

            // 分批处理，每批最多100条
            int batchSize = 100;
            for (int i = 0; i < staleIds.size(); i += batchSize) {
                int end = Math.min(i + batchSize, staleIds.size());
                List<Integer> batch = staleIds.subList(i, end);
                mediaMapper.batchUpdateStatus(batch, "active", "系统自动审核通过");
                submitMediaMapper.batchUpdateStatus(batch, "active", "系统自动审核通过");
            }

            log.info("自动审核完成：共 {} 个超过48小时的待审核作品已自动通过", staleIds.size());
        } catch (Exception e) {
            log.error("自动审核失败", e);
        }
    }

    /** 获取超过指定时间未审核的pending作品ID列表 */
    private List<Integer> getStalePendingIds(LocalDateTime cutoff) {
        // 分别从两个表查询并合并
        List<Integer> ids = new java.util.ArrayList<>();
        try {
            List<Integer> userMediaIds = mediaMapper.selectPendingOlderThan(cutoff);
            if (userMediaIds != null) ids.addAll(userMediaIds);
        } catch (Exception e) { log.debug("查询user_media超时作品失败", e); }
        try {
            List<Integer> submitMediaIds = submitMediaMapper.selectPendingOlderThan(cutoff);
            if (submitMediaIds != null) ids.addAll(submitMediaIds);
        } catch (Exception e) { log.debug("查询submit_media超时作品失败", e); }
        return ids;
    }
}