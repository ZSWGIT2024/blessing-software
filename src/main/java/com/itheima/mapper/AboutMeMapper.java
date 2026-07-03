package com.itheima.mapper;

import com.itheima.pojo.AboutMe;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 打赏记录 Mapper
 */
@Mapper
public interface AboutMeMapper {

    @Insert("INSERT INTO about_me(user_id, username, amount, payer_account, payment_method, message, status) " +
            "VALUES(#{userId}, #{username}, #{amount}, #{payerAccount}, #{paymentMethod}, #{message}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(AboutMe aboutMe);

    @Update("UPDATE about_me SET user_id=#{userId}, username=#{username}, amount=#{amount}, " +
            "payer_account=#{payerAccount}, payment_method=#{paymentMethod}, message=#{message}, status=#{status} " +
            "WHERE id=#{id}")
    void update(AboutMe aboutMe);

    @Delete("DELETE FROM about_me WHERE id = #{id}")
    void deleteById(@Param("id") Long id);

    @Select("SELECT * FROM about_me WHERE id = #{id}")
    AboutMe findById(@Param("id") Long id);

    // 分页查询已确认的打赏（联表查用户头像）
    List<AboutMe> findConfirmedPage(@Param("offset") Integer offset, @Param("limit") Integer limit);

    // 统计已确认打赏总数
    @Select("SELECT COUNT(*) FROM about_me WHERE status = 1")
    Long countConfirmed();

    // 获取最新打赏（前N条）
    List<AboutMe> findLatest(@Param("limit") Integer limit);

    // 管理员分页查询所有打赏
    List<AboutMe> findAdminPage(@Param("offset") Integer offset,
                                @Param("limit") Integer limit,
                                @Param("keyword") String keyword,
                                @Param("status") Integer status);

    // 管理员统计所有打赏总数
    Long countAdmin(@Param("keyword") String keyword, @Param("status") Integer status);
}
