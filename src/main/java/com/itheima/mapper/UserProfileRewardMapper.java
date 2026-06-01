package com.itheima.mapper;

import com.itheima.pojo.UserProfileReward;
import org.apache.ibatis.annotations.*;

@Mapper
public interface UserProfileRewardMapper {

    @Insert("INSERT INTO user_profile_reward(user_id, exp_awarded, coin_awarded, create_time) " +
            "VALUES(#{userId}, #{expAwarded}, #{coinAwarded}, now())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(UserProfileReward record);

    @Select("SELECT * FROM user_profile_reward WHERE user_id = #{userId}")
    UserProfileReward findByUserId(@Param("userId") Integer userId);

    @Select("SELECT COUNT(*) FROM user_profile_reward WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") Integer userId);
}
