package com.itheima.mapper;

import com.itheima.pojo.WelcomePageDismiss;
import org.apache.ibatis.annotations.*;

import java.time.LocalDate;

/**
 * 欢迎页"今日不再展示" Mapper
 */
@Mapper
public interface WelcomePageDismissMapper {

    /** 插入 dismiss 记录 */
    @Insert("INSERT INTO welcome_page_dismiss(user_id, dismiss_date) VALUES(#{userId}, #{dismissDate})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(WelcomePageDismiss dismiss);

    /** 查询某用户在指定日期是否有 dismiss 记录 */
    @Select("SELECT * FROM welcome_page_dismiss WHERE user_id = #{userId} AND dismiss_date = #{dismissDate} LIMIT 1")
    WelcomePageDismiss findByUserAndDate(@Param("userId") Integer userId, @Param("dismissDate") LocalDate dismissDate);
}
