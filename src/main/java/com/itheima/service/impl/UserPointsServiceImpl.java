package com.itheima.service.impl;

import com.itheima.exception.BusinessException;
import com.itheima.mapper.UserExpRecordMapper;
import com.itheima.mapper.UserMapper;
import com.itheima.mapper.UserPointsMapper;
import com.itheima.pojo.Notification;
import com.itheima.pojo.User;
import com.itheima.pojo.UserPoints;
import com.itheima.service.NotificationService;
import com.itheima.service.UserPointsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserPointsServiceImpl implements UserPointsService {

    private final UserMapper userMapper;

    private final UserPointsMapper userPointsMapper;

    private final UserExpRecordMapper userExpRecordMapper;

    private final NotificationService notificationService;

    @Override
    public Integer getUserCoinBalance(Integer userId) {
        return userMapper.getCoinBalance(userId);
    }

    @Override
    public Object getPointsRecords(Integer userId, Integer page, Integer size) {
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 20;

        int offset = (page - 1) * size;

        // 查询总记录数
        List<UserPoints> allRecords = userPointsMapper.findByUserId(userId);
        int total = allRecords.size();

        // 分页查询
        List<UserPoints> records = userPointsMapper.findPage(userId, offset, size);

        // 统计信息
        Map<String, Long> stats = userPointsMapper.getStatistics(userId);

        return Map.of(
                "page", page,
                "size", size,
                "total", total,
                "totalPages", (int) Math.ceil((double) total / size),
                "records", records,
                "statistics", stats
        );
    }

    @Override
    @Transactional
    public Map<String, Object> earnPoints(Integer userId, Integer amount,
                                          String businessType, Integer businessId, String description) {
        if (amount <= 0) {
            throw new IllegalArgumentException("电力数量必须大于0");
        }

        // 获取当前余额
        Integer oldBalance = userMapper.getCoinBalance(userId);
        if (oldBalance == null) {
            throw new BusinessException("用户不存在");
        }

        int newBalance = oldBalance + amount;

        // 原子操作增加电力
        int affected = userMapper.addCoinBalance(userId, amount);
        if (affected == 0) {
            throw new BusinessException("增加电力失败");
        }

        // 记录电力流水
        UserPoints record = new UserPoints();
        record.setUserId(userId);
        record.setTransactionType("earn");
        record.setAmount(amount);
        record.setBalanceAfter(newBalance);
        record.setBusinessType(businessType);
        record.setBusinessId(businessId);
        record.setDescription(description);

        userPointsMapper.insert(record);

        log.info("用户 {} 赚取电力: {}，业务类型: {}，描述: {}，旧余额: {}，新余额: {}",
                userId, amount, businessType, description, oldBalance, newBalance);

        return Map.of(
                "success", true,
                "userId", userId,
                "amount", amount,
                "oldBalance", oldBalance,
                "newBalance", newBalance,
                "recordId", record.getId(),
                "message", "电力赚取成功"
        );
    }

    @Override
    @Transactional
    public Map<String, Object> spendPoints(Integer userId, Integer amount,
                                           String businessType, Integer businessId, String description,
                                           Integer mediaId, String mediaSource, String mediaType,
                                           Integer ownerId, String mediaTitle) {
        if (amount <= 0) {
            throw new IllegalArgumentException("消费电力数量必须大于0");
        }

        // 获取当前余额
        Integer oldBalance = userMapper.getCoinBalance(userId);
        if (oldBalance == null) {
            throw new BusinessException("用户不存在");
        }

        if (oldBalance < amount) {
            throw new BusinessException("电力不足，当前余额：" + oldBalance);
        }

        int newBalance = oldBalance - amount;

        // 原子操作扣除电力（带检查）
        int affected = userMapper.deductCoinBalance(userId, amount);
        if (affected == 0) {
            throw new BusinessException("扣除电力失败，可能电力不足");
        }

        // 记录消费者电力流水
        UserPoints record = new UserPoints();
        record.setUserId(userId);
        record.setTransactionType("spend");
        record.setAmount(-amount);
        record.setBalanceAfter(newBalance);
        record.setBusinessType(businessType);
        record.setBusinessId(businessId);
        record.setDescription(description);
        if (mediaId != null) record.setMediaId(mediaId);
        if (mediaSource != null) record.setMediaSource(mediaSource);
        if (mediaType != null) record.setMediaType(mediaType);

        userPointsMapper.insert(record);

        // 收益分成：给资源所有者加电力（非自己下载自己的）
        String revenueMsg = null;
        if (ownerId != null && !ownerId.equals(userId)) {
            Integer ownerOldBalance = userMapper.getCoinBalance(ownerId);
            if (ownerOldBalance != null) {
                int ownerNewBalance = ownerOldBalance + amount;
                userMapper.addCoinBalance(ownerId, amount);

                // 记录所有者的收益流水
                UserPoints earnRecord = new UserPoints();
                earnRecord.setUserId(ownerId);
                earnRecord.setTransactionType("earn");
                earnRecord.setAmount(amount);
                earnRecord.setBalanceAfter(ownerNewBalance);
                earnRecord.setBusinessType(businessType + "_revenue");
                earnRecord.setBusinessId(businessId);
                earnRecord.setDescription("用户下载资源收益: " + description);
                if (mediaId != null) earnRecord.setMediaId(mediaId);
                if (mediaSource != null) earnRecord.setMediaSource(mediaSource);
                if (mediaType != null) earnRecord.setMediaType(mediaType);

                userPointsMapper.insert(earnRecord);

                revenueMsg = "收益分成: 所有者 " + ownerId + " 获得 " + amount + " 电力";

                // 发送系统通知给资源所有者
                try {
                    String buyerName = userMapper.findUserById(userId) != null ?
                            userMapper.findUserById(userId).getUsername() : "未知用户";
                    String title = mediaType != null && mediaType.equals("video") ? "视频" : "图片";
                    String notifTitle = "下载收益通知";
                    String notifContent = "用户 " + buyerName + " 下载了您的" + title + "作品《" +
                            (mediaTitle != null ? mediaTitle : "未命名") + "》，恭喜获得 " + amount + "⚡️ 电力奖励！";

                    Notification notif = new Notification();
                    notif.setUserId(ownerId);
                    notif.setType("system");
                    notif.setTitle(notifTitle);
                    notif.setContent(notifContent);
                    notif.setRelatedId(businessId);
                    notif.setRelatedType("download_revenue");
                    notif.setRelatedUserId(userId);

                    notificationService.sendNotification(notif);
                } catch (Exception e) {
                    log.warn("发送下载收益通知失败: ownerId={}", ownerId, e);
                }
            }
        }

        log.info("用户 {} 消费电力: {}，业务类型: {}，描述: {}，旧余额: {}，新余额: {}，{}",
                userId, amount, businessType, description, oldBalance, newBalance,
                revenueMsg != null ? revenueMsg : "无收益分成");

        Map<String, Object> result = new HashMap<>(Map.of(
                "success", true,
                "userId", userId,
                "amount", amount,
                "oldBalance", oldBalance,
                "newBalance", newBalance,
                "recordId", record.getId(),
                "message", "电力消费成功"
        ));
        if (revenueMsg != null) result.put("revenueMsg", revenueMsg);

        return result;
    }

    /** 记录下载事件（免费/VIP下载不扣电力，仅做数据追踪） */
    @Override
    @Transactional
    public Map<String, Object> recordDownload(Integer userId, String downloadType,
                                               Integer mediaId, String mediaSource,
                                               String mediaType, String description) {
        Integer balance = userMapper.getCoinBalance(userId);
        if (balance == null) balance = 0;

        UserPoints record = new UserPoints();
        record.setUserId(userId);
        record.setTransactionType("spend");
        record.setAmount(0); // 免费/VIP下载不扣电力
        record.setBalanceAfter(balance);
        record.setBusinessType("download");
        record.setBusinessId(mediaId);
        record.setDescription(description);
        record.setMediaId(mediaId);
        record.setMediaSource(mediaSource);
        record.setMediaType(mediaType);

        Map<String, Object> extra = new HashMap<>();
        extra.put("downloadType", downloadType);
        record.setExtraData(extra);

        userPointsMapper.insert(record);
        return Map.of("success", true, "recordId", record.getId());
    }

    /** 带extraData的电力消费 */
    @Override
    @Transactional
    public Map<String, Object> spendPointsWithExtra(Integer userId, Integer amount,
                                                     String businessType, Integer businessId,
                                                     String description, Map<String, Object> extraData) {
        if (amount <= 0) {
            throw new IllegalArgumentException("消费电力数量必须大于0");
        }

        Integer oldBalance = userMapper.getCoinBalance(userId);
        if (oldBalance == null) throw new BusinessException("用户不存在");
        if (oldBalance < amount) throw new BusinessException("电力不足，当前余额：" + oldBalance);

        int newBalance = oldBalance - amount;
        int affected = userMapper.deductCoinBalance(userId, amount);
        if (affected == 0) throw new BusinessException("扣除电力失败");

        UserPoints record = new UserPoints();
        record.setUserId(userId);
        record.setTransactionType("spend");
        record.setAmount(-amount);
        record.setBalanceAfter(newBalance);
        record.setBusinessType(businessType);
        record.setBusinessId(businessId);
        record.setDescription(description);
        record.setExtraData(extraData);
        if (extraData != null) {
            if (extraData.get("mediaId") instanceof Number)
                record.setMediaId(((Number) extraData.get("mediaId")).intValue());
            record.setMediaSource((String) extraData.get("mediaSource"));
            record.setMediaType((String) extraData.get("mediaType"));
        }

        userPointsMapper.insert(record);

        log.info("用户 {} 消费电力: {}，业务: {}，余额: {}→{}", userId, amount, businessType, oldBalance, newBalance);

        return Map.of("success", true, "userId", userId, "amount", amount,
                "oldBalance", oldBalance, "newBalance", newBalance,
                "recordId", record.getId());
    }

    @Override
    @Transactional
    public Map<String, Object> rewardPoints(Integer userId, Integer amount, String description) {
        if (amount <= 0) {
            throw new IllegalArgumentException("奖励电力数量必须大于0");
        }

        // 获取当前余额
        Integer oldBalance = userMapper.getCoinBalance(userId);
        if (oldBalance == null) {
            throw new BusinessException("用户不存在");
        }

        int newBalance = oldBalance + amount;

        // 原子操作增加电力
        int affected = userMapper.addCoinBalance(userId, amount);
        if (affected == 0) {
            throw new BusinessException("奖励电力失败");
        }

        // 记录电力流水
        UserPoints record = new UserPoints();
        record.setUserId(userId);
        record.setTransactionType("reward");
        record.setAmount(amount);
        record.setBalanceAfter(newBalance);
        record.setBusinessType("system");
        record.setDescription(description);

        userPointsMapper.insert(record);

        log.info("用户 {} 获得系统奖励电力: {}，描述: {}，旧余额: {}，新余额: {}",
                userId, amount, description, oldBalance, newBalance);

        return Map.of(
                "success", true,
                "userId", userId,
                "amount", amount,
                "oldBalance", oldBalance,
                "newBalance", newBalance,
                "recordId", record.getId(),
                "message", "电力奖励成功"
        );
    }

    @Override
    public boolean hasEnoughPoints(Integer userId, Integer requiredAmount) {
        Integer balance = userMapper.getCoinBalance(userId);
        return balance != null && balance >= requiredAmount;
    }

    @Override
    public Integer getTodayEarnedPoints(Integer userId) {
        return userPointsMapper.sumTodayEarned(userId);
    }

    @Override
    public Map<String, Long> getPointsStatistics(Integer userId) {
        return userPointsMapper.getStatistics(userId);
    }

    // ===== 新增的实用方法，使用之前未用的Mapper =====

    /**
     * 根据交易类型查询流水
     */
    public List<UserPoints> getRecordsByType(Integer userId, String transactionType) {
        return userPointsMapper.findByTransactionType(userId, transactionType);
    }

    /**
     * 根据业务类型查询流水
     */
    public List<UserPoints> getRecordsByBusinessType(Integer userId, String businessType) {
        return userPointsMapper.findByBusinessType(userId, businessType);
    }

    /**
     * 查询时间段内的流水
     */
    public List<UserPoints> getRecordsByTimeRange(Integer userId, LocalDateTime startTime, LocalDateTime endTime) {
        return userPointsMapper.findByTimeRange(userId, startTime, endTime);
    }

    /**
     * 获取最近的电力记录
     */
    public UserPoints getLatestRecord(Integer userId) {
        return userPointsMapper.findLatest(userId);
    }

    /**
     * 获取用户本月电力收入
     */
    public Integer getMonthlyEarned(Integer userId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfMonth = now.withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
        LocalDateTime endOfMonth = now.withDayOfMonth(now.getMonth().length(now.toLocalDate().isLeapYear()))
                .withHour(23).withMinute(59).withSecond(59);

        List<UserPoints> records = userPointsMapper.findByTimeRange(userId, startOfMonth, endOfMonth);

        return records.stream()
                .filter(r -> r.getAmount() > 0)
                .mapToInt(UserPoints::getAmount)
                .sum();
    }

    /**
     * 获取用户本周电力消费
     */
    public Integer getWeeklySpent(Integer userId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfWeek = now.with(DayOfWeek.MONDAY)
                .withHour(0).withMinute(0).withSecond(0);
        LocalDateTime endOfWeek = startOfWeek.plusDays(6)
                .withHour(23).withMinute(59).withSecond(59);

        List<UserPoints> records = userPointsMapper.findByTimeRange(userId, startOfWeek, endOfWeek);

        return records.stream()
                .filter(r -> r.getAmount() < 0)
                .mapToInt(r -> Math.abs(r.getAmount()))
                .sum();
    }

    /** 获取今日各业务类型的执行次数（查询 user_exp_record 表） */
    public Map<String, Integer> getTodayActionCounts(Integer userId) {
        List<Map<String, Object>> rows = userExpRecordMapper.countGroupedByActionToday(userId);
        Map<String, Integer> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            String type = (String) row.get("action_type");
            Object cnt = row.get("cnt");
            result.put(type, cnt != null ? ((Number) cnt).intValue() : 0);
        }
        return result;
    }

    /** 管理员：获取积分流水统计概览 */
    public List<Map<String, Object>> getDailySummary(String startDate) {
        return userPointsMapper.getDailySummary(startDate);
    }

    /** 管理员：获取下载统计 */
    public List<Map<String, Object>> getDownloadStats(String startDate) {
        return userPointsMapper.getDownloadStats(startDate);
    }

    /** 管理员：获取所有积分流水 */
    public List<Map<String, Object>> getAllTransactions(int page, int size) {
        int offset = (page - 1) * size;
        return userPointsMapper.findAllWithUser(offset, size);
    }
}