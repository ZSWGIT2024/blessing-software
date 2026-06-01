package com.itheima.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 限流配置属性
 * 绑定 application.yml 中 rate-limit 前缀的配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "rate-limit")
public class RateLimitProperties {

    /** 主开关，false 时所有限流关闭 */
    private boolean enabled = true;

    /** IP级别限流 */
    private IpConfig ip = new IpConfig();

    /** 用户级别限流 */
    private UserConfig user = new UserConfig();

    /** 各接口限流配置（key -> EndpointConfig） */
    private Map<String, EndpointConfig> endpoints = new HashMap<>();

    /** 接口默认限流配置 */
    private EndpointConfig defaultEndpoint = new EndpointConfig(60, 60);

    @Data
    public static class IpConfig {
        private boolean enabled = true;
        private int limit = 600;
        private int windowSeconds = 60;
    }

    @Data
    public static class UserConfig {
        private boolean enabled = true;
        private int limit = 300;
        private int windowSeconds = 60;
    }

    @Data
    public static class EndpointConfig {
        private int limit = 60;
        private int windowSeconds = 60;

        public EndpointConfig() {}

        public EndpointConfig(int limit, int windowSeconds) {
            this.limit = limit;
            this.windowSeconds = windowSeconds;
        }
    }
}
