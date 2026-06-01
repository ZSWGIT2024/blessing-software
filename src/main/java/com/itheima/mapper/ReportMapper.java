package com.itheima.mapper;

import com.itheima.pojo.Report;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ReportMapper {

    /**
     * 新增举报记录
     */
    @Insert("INSERT INTO report(reporter_id, target_type, target_id, reason, status, create_time) " +
            "VALUES(#{reporterId}, #{targetType}, #{targetId}, #{reason}, #{status}, now())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Report report);

    /**
     * 根据ID查询举报记录
     */
    @Select("SELECT * FROM report WHERE id = #{id}")
    Report findById(@Param("id") Integer id);

    /**
     * 根据目标查询举报列表
     */
    @Select("SELECT * FROM report WHERE target_type = #{targetType} AND target_id = #{targetId} " +
            "ORDER BY create_time DESC")
    List<Report> findByTarget(@Param("targetType") String targetType, @Param("targetId") Integer targetId);

    /**
     * 管理员分页查询举报列表 —— XML: ReportMapper.xml
     */
    List<Report> findPageForAdmin(@Param("offset") Integer offset,
                                   @Param("limit") Integer limit,
                                   @Param("status") String status,
                                   @Param("targetType") String targetType,
                                   @Param("targetId") Integer targetId);

    /**
     * 更新举报状态
     */
    @Update("UPDATE report SET status = #{status}, handler_id = #{handlerId}, " +
            "handle_result = #{handleResult}, handle_time = now() " +
            "WHERE id = #{id}")
    int updateStatus(@Param("id") Integer id,
                     @Param("status") String status,
                     @Param("handlerId") Integer handlerId,
                     @Param("handleResult") String handleResult);
}
