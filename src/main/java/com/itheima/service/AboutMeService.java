package com.itheima.service;

import com.itheima.pojo.AboutMe;

import java.util.List;
import java.util.Map;

/**
 * 打赏记录 Service
 */
public interface AboutMeService {

    /**
     * 新增打赏记录
     */
    void add(AboutMe aboutMe);

    /**
     * 更新打赏记录
     */
    void update(AboutMe aboutMe);

    /**
     * 删除打赏记录
     */
    void deleteById(Long id);

    /**
     * 根据ID查询
     */
    AboutMe findById(Long id);

    /**
     * 查询已确认的打赏（分页，公开）
     */
    Map<String, Object> findConfirmedPage(Integer pageNum, Integer pageSize);

    /**
     * 获取最新打赏
     */
    List<AboutMe> findLatest(Integer limit);

    /**
     * 管理员分页查询
     */
    Map<String, Object> findAdminPage(Integer pageNum, Integer pageSize, String keyword, Integer status);
}
