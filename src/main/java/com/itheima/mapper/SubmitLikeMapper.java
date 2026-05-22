package com.itheima.mapper;


import com.itheima.pojo.MediaLike;
import org.apache.ibatis.annotations.*;

@Mapper
public interface SubmitLikeMapper {

    /**
     * 插入点赞记录
     */
    @Insert("INSERT INTO submit_like (media_id, user_id, create_time) " +
            "VALUES (#{mediaId}, #{userId}, #{createTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(MediaLike mediaLike);

    /**
     * 根据ID删除
     */
    @Delete("DELETE FROM submit_like WHERE id = #{id}")
    int delete(Integer id);

    /**
     * 查询用户对某个媒体的点赞记录
     */
    @Select("SELECT * FROM submit_like WHERE media_id = #{mediaId} AND user_id = #{userId}")
    MediaLike selectByMediaAndUser(@Param("mediaId") Integer mediaId, @Param("userId") Integer userId);

    /**
     * 统计用户对某个媒体的点赞次数
     */
    @Select("SELECT COUNT(*) FROM submit_like WHERE media_id = #{mediaId} AND user_id = #{userId}")
    Integer countByMediaAndUser(@Param("mediaId") Integer mediaId, @Param("userId") Integer userId);

    /** 批量查询点赞状态（替代 N 次 countByMediaAndUser，解决 N+1 问题） */
    @Select("<script>SELECT media_id FROM submit_like WHERE user_id = #{userId} AND media_id IN "
            + "<foreach collection='mediaIds' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    java.util.Set<Integer> selectLikedMediaIds(@Param("userId") Integer userId, @Param("mediaIds") java.util.List<Integer> mediaIds);
}
