package com.itheima.service;

/**
 * 限流服务接口
 */
public interface RateLimitService {

    /**
     * 通用限流检查（固定窗口计数器）
     *
     * @param key           Redis key
     * @param limit         窗口内最大请求数
     * @param windowSeconds 时间窗口（秒）
     * @return true=放行, false=限流
     */
    boolean checkRateLimit(String key, int limit, int windowSeconds);

    /** IP 级别限流检查 */
    boolean checkIpRate(String ip, int limit, int windowSeconds);

    /** 用户ID 级别限流检查 */
    boolean checkUserRate(Integer userId, int limit, int windowSeconds);

    /** 接口级限流检查（按IP） */
    boolean checkEndpointByIp(String endpointKey, String ip, int limit, int windowSeconds);

    /** 接口级限流检查（按用户ID） */
    boolean checkEndpointByUser(String endpointKey, Integer userId, int limit, int windowSeconds);

    /** 重置指定key的限流计数 */
    void resetRateLimit(String key);

    // ===== 兼容旧方法（WebSocket路径仍在使用） =====

    /** @deprecated 使用 checkEndpointByUser 替代 */
    @Deprecated
    boolean checkMessageRate(Integer userId);

    /** @deprecated 使用 checkEndpointByUser 替代 */
    @Deprecated
    boolean checkFriendApplyRate(Integer userId);

    /** @deprecated 使用 checkEndpointByUser 替代 */
    @Deprecated
    boolean checkFollowRate(Integer userId);

    /** @deprecated 使用 checkEndpointByUser 替代 */
    @Deprecated
    boolean checkGroupMessageRate(Integer userId, String groupId);

    /** @deprecated 使用 checkEndpointByUser 替代 */
    @Deprecated
    boolean checkWorldChatRate(Integer userId);
}
