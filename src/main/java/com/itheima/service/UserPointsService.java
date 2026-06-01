package com.itheima.service;

import com.itheima.pojo.UserPoints;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface UserPointsService {

    /**
     * 获取用户电力余额
     */
    Integer getUserCoinBalance(Integer userId);

    /**
     * 获取用户电力流水记录
     */
    Object getPointsRecords(Integer userId, Integer page, Integer size);

    /**
     * 添加电力（赚取）
     */
    Map<String, Object> earnPoints(Integer userId, Integer amount, String businessType,
                                   Integer businessId, String description);

    /**
     * 消费电力
     */
    Map<String, Object> spendPoints(Integer userId, Integer amount, String businessType,
                                    Integer businessId, String description,
                                    Integer mediaId, String mediaSource, String mediaType,
                                    Integer ownerId, String mediaTitle);

    /**
     * 系统奖励电力
     */
    Map<String, Object> rewardPoints(Integer userId, Integer amount, String description);

    /**
     * 检查电力是否足够
     */
    boolean hasEnoughPoints(Integer userId, Integer requiredAmount);

    /**
     * 获取今日已获取电力
     */
    Integer getTodayEarnedPoints(Integer userId);

    /**
     * 获取电力统计
     */
    Map<String, Long> getPointsStatistics(Integer userId);


    // 在UserPointsService接口中添加：
    /**
     * 根据交易类型查询流水
     */
    List<UserPoints> getRecordsByType(Integer userId, String transactionType);

    /**
     * 根据业务类型查询流水
     */
    List<UserPoints> getRecordsByBusinessType(Integer userId, String businessType);

    /**
     * 查询时间段内的流水
     */
    List<UserPoints> getRecordsByTimeRange(Integer userId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 获取最近的电力记录
     */
    UserPoints getLatestRecord(Integer userId);

    /**
     * 获取用户本月电力收入
     */
    Integer getMonthlyEarned(Integer userId);

    /**
     * 获取用户本周电力消费
     */
    Integer getWeeklySpent(Integer userId);

    /** 获取今日各业务类型执行次数 */
    Map<String, Integer> getTodayActionCounts(Integer userId);

    /** 管理员：积分流水每日汇总 */
    List<Map<String, Object>> getDailySummary(String startDate);

    /** 管理员：下载统计 */
    List<Map<String, Object>> getDownloadStats(String startDate);

    /** 管理员：所有积分交易记录 */
    List<Map<String, Object>> getAllTransactions(int page, int size);

    /** 记录下载事件（免费/VIP下载，仅追踪不扣电力） */
    Map<String, Object> recordDownload(Integer userId, String downloadType,
                                       Integer mediaId, String mediaSource,
                                       String mediaType, String description);

    /** 带extraData的电力消费 */
    Map<String, Object> spendPointsWithExtra(Integer userId, Integer amount,
                                              String businessType, Integer businessId,
                                              String description, Map<String, Object> extraData);
}