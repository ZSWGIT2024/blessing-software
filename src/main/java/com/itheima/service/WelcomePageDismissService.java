package com.itheima.service;

/**
 * 欢迎页"今日不再展示" 服务接口
 */
public interface WelcomePageDismissService {

    /** 当前用户是否已在今天点击"不再展示" */
    boolean isDismissedToday(Integer userId);

    /** 记录当前用户今天不再展示 */
    void dismissToday(Integer userId);
}
