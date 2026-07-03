// 新建文件：com/itheima/websocket/ChatWebSocketInterceptor.java
package com.itheima.websocket;

import com.itheima.mapper.UserMapper;
import com.itheima.pojo.User;
import com.itheima.utils.JwtTokenService;
import com.itheima.utils.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChatWebSocketInterceptor implements HandshakeInterceptor {

    private final JwtUtil jwtUtil;
    private final JwtTokenService jwtTokenService;
    private final UserMapper userMapper;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        if (request instanceof ServletServerHttpRequest) {
            ServletServerHttpRequest servletRequest = (ServletServerHttpRequest) request;

            // 从URL参数中获取token
            String token = servletRequest.getServletRequest().getParameter("token");
            String userId = servletRequest.getServletRequest().getParameter("userId");

            log.info("WebSocket握手");

            // 使用 jwtTokenService 验证（含黑名单、Token版本检查——封禁用户Token自动失效）
            if (token != null && jwtTokenService.validateToken(token)) {
                // 从token中获取用户ID
                Integer tokenUserId = jwtUtil.getUserIdFromToken("Bearer " + token);

                if (userId != null && tokenUserId != null &&
                        userId.equals(String.valueOf(tokenUserId))) {

                    // 检查用户实时状态（防止Token版本未覆盖的边界情况）
                    User user = userMapper.findUserById(tokenUserId);
                    if (user == null) {
                        log.warn("WebSocket认证失败：用户不存在 userId={}", tokenUserId);
                        return false;
                    }
                    if ("banned".equals(user.getStatus())) {
                        log.warn("WebSocket认证被拒：用户已被封禁 userId={}", tokenUserId);
                        return false;
                    }

                    attributes.put("userId", tokenUserId);
                    attributes.put("token", token);

                    log.info("WebSocket认证成功");
                    return true;
                }
            }

            log.warn("WebSocket认证失败");
            return false;
        }
        return false;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // 可选：记录握手成功日志
        if (exception != null) {
            log.error("WebSocket握手异常", exception);
        } else {
            log.debug("WebSocket握手完成");
        }
    }
}