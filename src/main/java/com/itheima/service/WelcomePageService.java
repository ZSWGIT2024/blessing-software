package com.itheima.service;

import com.itheima.pojo.WelcomePage;

import java.util.List;

/**
 * 欢迎页面 Service
 */
public interface WelcomePageService {

    void add(WelcomePage wp);

    void update(WelcomePage wp);

    WelcomePage findById(Long id);

    /** 获取当前启用的欢迎页配置 */
    WelcomePage findActive();

    List<WelcomePage> findAll();

    /** 启用指定配置（先禁用全部，再启用目标） */
    void activate(Long id);
}
