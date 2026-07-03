package com.itheima.mapper;

import com.itheima.pojo.WelcomePage;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 欢迎页面配置 Mapper
 */
@Mapper
public interface WelcomePageMapper {

    @Insert("INSERT INTO welcome_page(media_type, media_url, welcome_title, welcome_subtitle, " +
            "update_content, template_type, event_enabled, event_title, event_target_time, event_description) " +
            "VALUES(#{mediaType}, #{mediaUrl}, #{welcomeTitle}, #{welcomeSubtitle}, " +
            "#{updateContent}, #{templateType}, #{eventEnabled}, #{eventTitle}, #{eventTargetTime}, #{eventDescription})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(WelcomePage wp);

    @Update("UPDATE welcome_page SET media_type=#{mediaType}, media_url=#{mediaUrl}, " +
            "welcome_title=#{welcomeTitle}, welcome_subtitle=#{welcomeSubtitle}, " +
            "update_content=#{updateContent}, template_type=#{templateType}, " +
            "event_enabled=#{eventEnabled}, event_title=#{eventTitle}, " +
            "event_target_time=#{eventTargetTime}, event_description=#{eventDescription}, " +
            "is_active=#{isActive} WHERE id=#{id}")
    void update(WelcomePage wp);

    @Select("SELECT * FROM welcome_page WHERE is_active = 1 LIMIT 1")
    WelcomePage findActive();

    @Select("SELECT * FROM welcome_page WHERE id = #{id}")
    WelcomePage findById(@Param("id") Long id);

    @Select("SELECT * FROM welcome_page ORDER BY id DESC")
    List<WelcomePage> findAll();

    /** 将所有记录的 is_active 置为 0 */
    @Update("UPDATE welcome_page SET is_active = 0")
    void deactivateAll();

    /** 将指定 ID 的记录启用 */
    @Update("UPDATE welcome_page SET is_active = 1 WHERE id = #{id}")
    void activateById(@Param("id") Long id);
}
