package com.itheima.mapper;

import com.itheima.pojo.VideoDanmaku;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface VideoDanmakuMapper {

    @Insert("INSERT INTO video_danmaku (video_id, media_source, user_id, username, content, color, position, font_size, create_time) " +
            "VALUES (#{videoId}, #{mediaSource}, #{userId}, #{username}, #{content}, #{color}, #{position}, #{fontSize}, NOW())")
    int insert(VideoDanmaku danmaku);

    @Select("SELECT * FROM video_danmaku WHERE video_id = #{videoId} AND media_source = #{mediaSource} " +
            "ORDER BY position ASC, create_time ASC")
    List<VideoDanmaku> selectByVideo(@Param("videoId") Integer videoId, @Param("mediaSource") String mediaSource);

    @Select("SELECT * FROM video_danmaku WHERE video_id = #{videoId} AND media_source = #{mediaSource} " +
            "AND position >= #{startTime} AND position <= #{endTime} " +
            "ORDER BY position ASC, create_time ASC")
    List<VideoDanmaku> selectByVideoAndTimeRange(@Param("videoId") Integer videoId,
                                                  @Param("mediaSource") String mediaSource,
                                                  @Param("startTime") java.math.BigDecimal startTime,
                                                  @Param("endTime") java.math.BigDecimal endTime);

    @Delete("DELETE FROM video_danmaku WHERE id = #{id} AND user_id = #{userId}")
    int deleteById(@Param("id") Long id, @Param("userId") Integer userId);
}
