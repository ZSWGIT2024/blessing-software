package com.itheima.controller;

import com.itheima.annotation.RequireAdmin;
import com.itheima.common.UserConstant;
import com.itheima.mapper.UserMapper;
import com.itheima.pojo.Result;
import com.itheima.pojo.User;
import com.itheima.pojo.UserPoints;
import com.itheima.pojo.VipConfig;
import com.itheima.service.UserPointsService;
import com.itheima.service.VipConfigService;
import com.itheima.utils.ThreadLocalUtil;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user/points")
@Validated
@Slf4j
@RequiredArgsConstructor
public class UserPointsController {

    private final UserPointsService userPointsService;

    private final VipConfigService vipConfigService;

    private final UserMapper userMapper;

    /**
     * 获取用户电力余额
     */
    @GetMapping("/balance")
    public Result<Integer> getCoinBalance() {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");

        Integer balance = userPointsService.getUserCoinBalance(userId);
        return Result.success(balance);
    }

    /**
     * 获取电力流水记录
     */
    @GetMapping("/records")
    public Result<Object> getPointsRecords(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");

        Object records = userPointsService.getPointsRecords(userId, page, size);
        return Result.success(records);
    }

    /**
     * 电力赚取记录（如完成任务等）
     */
    @PostMapping("/earn")
    public Result<Map<String, Object>> earnPoints(
            @RequestParam @Min(1) Integer amount,
            @RequestParam String businessType,
            @RequestParam(required = false) Integer businessId,
            @RequestParam String description) {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");

        try {
            Map<String, Object> result = userPointsService.earnPoints(userId, amount,
                    businessType, businessId, description);
            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 电力消费
     */
    @PostMapping("/spend")
    public Result<Map<String, Object>> spendPoints(
            @RequestParam @Min(1) Integer amount,
            @RequestParam String businessType,
            @RequestParam(required = false) Integer businessId,
            @RequestParam String description,
            @RequestParam(required = false) Integer mediaId,
            @RequestParam(required = false) String mediaSource,
            @RequestParam(required = false) String mediaType,
            @RequestParam(required = false) Integer ownerId,
            @RequestParam(required = false) String mediaTitle) {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");

        try {
            Map<String, Object> result = userPointsService.spendPoints(userId, amount,
                    businessType, businessId, description, mediaId, mediaSource, mediaType,
                    ownerId, mediaTitle);
            return Result.success(result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("电力消费失败: " + e.getMessage());
        }
    }

    /**
     * 获取今日已获取电力
     */
    @GetMapping("/today-earned")
    public Result<Integer> getTodayEarned() {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");

        Integer todayEarned = userPointsService.getTodayEarnedPoints(userId);
        return Result.success(todayEarned);
    }

    /**
     * 获取电力统计
     */
    @GetMapping("/statistics")
    public Result<Map<String, Long>> getStatistics() {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");

        Map<String, Long> statistics = userPointsService.getPointsStatistics(userId);
        return Result.success(statistics);
    }

    /**
     * 检查电力是否足够
     */
    @GetMapping("/check-enough")
    public Result<Boolean> checkEnoughPoints(@RequestParam @Min(1) Integer requiredAmount) {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");

        boolean hasEnough = userPointsService.hasEnoughPoints(userId, requiredAmount);
        return Result.success(hasEnough);
    }


    // 在UserPointsController中添加以下方法：

    /**
     * 根据交易类型查询电力流水
     */
    @GetMapping("/records/type/{transactionType}")
    public Result<List<UserPoints>> getRecordsByType(@PathVariable String transactionType) {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");

        List<UserPoints> records = userPointsService.getRecordsByType(userId, transactionType);
        return Result.success(records);
    }

    /**
     * 根据业务类型查询电力流水
     */
    @GetMapping("/records/business/{businessType}")
    public Result<List<UserPoints>> getRecordsByBusinessType(@PathVariable String businessType) {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");

        List<UserPoints> records = userPointsService.getRecordsByBusinessType(userId, businessType);
        return Result.success(records);
    }

    /**
     * 获取最近的电力记录
     */
    @GetMapping("/records/latest")
    public Result<UserPoints> getLatestRecord() {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");

        UserPoints latest = userPointsService.getLatestRecord(userId);
        return Result.success(latest);
    }

    /**
     * 获取本月电力收入
     */
    @GetMapping("/monthly-earned")
    public Result<Integer> getMonthlyEarned() {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");

        Integer monthlyEarned = userPointsService.getMonthlyEarned(userId);
        return Result.success(monthlyEarned);
    }

    /**
     * 获取本周电力消费
     */
    @GetMapping("/weekly-spent")
    public Result<Integer> getWeeklySpent() {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");

        Integer weeklySpent = userPointsService.getWeeklySpent(userId);
        return Result.success(weeklySpent);
    }

    /** 获取今日各业务类型执行次数 */
    @GetMapping("/today-counts")
    public Result<Map<String, Integer>> getTodayActionCounts() {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");
        return Result.success(userPointsService.getTodayActionCounts(userId));
    }

    // ===== 管理员接口 =====

    /** 管理员：积分流水每日汇总 */
    @RequireAdmin
    @GetMapping("/admin/daily-summary")
    public Result<List<Map<String, Object>>> getDailySummary(
            @RequestParam(defaultValue = "30") int days) {
        String startDate = java.time.LocalDate.now().minusDays(days).toString();
        return Result.success(userPointsService.getDailySummary(startDate));
    }

    /** 管理员：下载统计 */
    @RequireAdmin
    @GetMapping("/admin/download-stats")
    public Result<List<Map<String, Object>>> getDownloadStats(
            @RequestParam(defaultValue = "30") int days) {
        String startDate = java.time.LocalDate.now().minusDays(days).toString();
        return Result.success(userPointsService.getDownloadStats(startDate));
    }

    /** 管理员：所有积分交易记录 */
    @RequireAdmin
    @GetMapping("/admin/transactions")
    public Result<List<Map<String, Object>>> getAllTransactions(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int size) {
        return Result.success(userPointsService.getAllTransactions(page, size));
    }

    /** 记录下载事件（免费/VIP下载不扣电力，仅追踪统计） */
    @PostMapping("/record-download")
    public Result<Map<String, Object>> recordDownload(
            @RequestParam String downloadType,
            @RequestParam Integer mediaId,
            @RequestParam String mediaSource,
            @RequestParam String mediaType,
            @RequestParam String description) {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");
        return Result.success(userPointsService.recordDownload(userId, downloadType,
                mediaId, mediaSource, mediaType, description));
    }

    /** 电力消费（支持extraData） */
    @PostMapping("/spend-with-extra")
    public Result<Map<String, Object>> spendPointsWithExtra(
            @RequestParam @Min(1) Integer amount,
            @RequestParam String businessType,
            @RequestParam(required = false) Integer businessId,
            @RequestParam String description,
            @RequestBody(required = false) Map<String, Object> extraData) {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");
        try {
            return Result.success(userPointsService.spendPointsWithExtra(userId, amount,
                    businessType, businessId, description, extraData));
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

}