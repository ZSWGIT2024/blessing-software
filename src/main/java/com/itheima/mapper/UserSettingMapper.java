package com.itheima.mapper;

import com.itheima.pojo.UserSetting;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface UserSettingMapper {

    @Select("SELECT * FROM user_setting WHERE user_id = #{userId}")
    UserSetting selectByUserId(Integer userId);

    @Insert("INSERT INTO user_setting (user_id, profile_visibility, post_visibility, allow_stranger_messages, "
            + "mute_status, mute_reason, mute_end_time, mute_set_by_id, "
            + "ban_status, ban_reason, ban_end_time, ban_set_by_id, "
            + "social_links, social_links_visibility, create_time, update_time) "
            + "VALUES (#{userId}, #{profileVisibility}, #{postVisibility}, #{allowStrangerMessages}, "
            + "#{muteStatus}, #{muteReason}, #{muteEndTime}, #{muteSetById}, "
            + "#{banStatus}, #{banReason}, #{banEndTime}, #{banSetById}, "
            + "#{socialLinks}, #{socialLinksVisibility}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(UserSetting setting);

    @Update("UPDATE user_setting SET "
            + "profile_visibility = #{profileVisibility}, post_visibility = #{postVisibility}, "
            + "allow_stranger_messages = #{allowStrangerMessages}, "
            + "social_links_visibility = #{socialLinksVisibility}, update_time = NOW() "
            + "WHERE user_id = #{userId}")
    int updatePrivacySettings(UserSetting setting);

    @Update("UPDATE user_setting SET "
            + "mute_status = #{muteStatus}, mute_reason = #{muteReason}, "
            + "mute_end_time = #{muteEndTime}, mute_set_by_id = #{muteSetById}, update_time = NOW() "
            + "WHERE user_id = #{userId}")
    int updateMuteInfo(UserSetting setting);

    @Update("UPDATE user_setting SET "
            + "ban_status = #{banStatus}, ban_reason = #{banReason}, "
            + "ban_end_time = #{banEndTime}, ban_set_by_id = #{banSetById}, update_time = NOW() "
            + "WHERE user_id = #{userId}")
    int updateBanInfo(UserSetting setting);

    /** 查询所有需要自动解除的禁言或封禁 */
    @Select("SELECT us.* FROM user_setting us "
            + "WHERE (us.mute_status = 'muted' AND us.mute_end_time < NOW()) "
            + "OR (us.ban_status = 'banned' AND us.ban_end_time < NOW())")
    List<UserSetting> selectExpiredBans();

    /** 自动释放：清除禁言状态 */
    @Update("UPDATE user_setting SET mute_status = 'none', mute_end_time = NULL, "
            + "mute_reason = NULL, update_time = NOW() WHERE id = #{id}")
    int releaseMute(Long id);

    /** 自动释放：清除封禁状态 */
    @Update("UPDATE user_setting SET ban_status = 'none', ban_end_time = NULL, "
            + "ban_reason = NULL, update_time = NOW() WHERE id = #{id}")
    int releaseBan(Long id);

    /** 更新社交链接 */
    @Update("UPDATE user_setting SET social_links = #{socialLinks}, "
            + "social_links_visibility = #{socialLinksVisibility}, update_time = NOW() "
            + "WHERE user_id = #{userId}")
    int updateSocialLinks(UserSetting setting);
}
