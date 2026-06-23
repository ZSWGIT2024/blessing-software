package com.itheima.mapper;

import com.itheima.pojo.UserSearchHistory;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface UserSearchHistoryMapper {

    @Insert("INSERT INTO user_search_history (user_id, keyword) VALUES (#{userId}, #{keyword})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(UserSearchHistory history);

    @Select("SELECT * FROM user_search_history WHERE user_id = #{userId} ORDER BY create_time DESC LIMIT #{limit}")
    List<UserSearchHistory> findByUserId(@Param("userId") Integer userId, @Param("limit") int limit);

    @Delete("DELETE FROM user_search_history WHERE user_id = #{userId}")
    int deleteByUserId(@Param("userId") Integer userId);

    /** 删除同用户同关键词的旧记录（用于去重） */
    @Delete("DELETE FROM user_search_history WHERE user_id = #{userId} AND keyword = #{keyword}")
    int deleteByUserIdAndKeyword(@Param("userId") Integer userId, @Param("keyword") String keyword);

    /** 只保留该用户最新的20条，删除多余的 */
    @Delete("DELETE FROM user_search_history WHERE user_id = #{userId} AND id NOT IN (" +
            "SELECT t.id FROM (SELECT id FROM user_search_history WHERE user_id = #{userId} " +
            "ORDER BY create_time DESC LIMIT 20) t)")
    int deleteExcess(@Param("userId") Integer userId);
}
