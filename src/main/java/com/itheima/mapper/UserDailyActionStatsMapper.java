package com.itheima.mapper;

import com.itheima.pojo.UserDailyActionStats;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface UserDailyActionStatsMapper {

    /** 插入或累加当日行为统计 */
    @Insert("INSERT INTO user_daily_action_stats(user_id, action_date, action_type, exp_count, coin_count, total_exp, total_coin) " +
            "VALUES(#{userId}, CURDATE(), #{actionType}, #{expCount}, #{coinCount}, #{totalExp}, #{totalCoin}) " +
            "ON DUPLICATE KEY UPDATE " +
            "exp_count = exp_count + #{expCount}, coin_count = coin_count + #{coinCount}, " +
            "total_exp = total_exp + #{totalExp}, total_coin = total_coin + #{totalCoin}, update_time = now()")
    int upsert(UserDailyActionStats stats);

    /** 获取用户今日所有行为统计 */
    @Select("SELECT * FROM user_daily_action_stats WHERE user_id = #{userId} AND action_date = CURDATE()")
    List<UserDailyActionStats> selectTodayByUserId(@Param("userId") Integer userId);

    /** 获取用户今日各行为的执行次数（前端进度展示用） */
    @Select("SELECT action_type, coin_count as cnt FROM user_daily_action_stats " +
            "WHERE user_id = #{userId} AND action_date = CURDATE()")
    List<Map<String, Object>> selectTodayCounts(@Param("userId") Integer userId);

    /** 获取用户指定日期范围的行为统计 */
    @Select("SELECT * FROM user_daily_action_stats WHERE user_id = #{userId} AND action_date BETWEEN #{startDate} AND #{endDate} ORDER BY action_date DESC")
    List<UserDailyActionStats> selectByDateRange(@Param("userId") Integer userId,
                                                  @Param("startDate") String startDate,
                                                  @Param("endDate") String endDate);
}
