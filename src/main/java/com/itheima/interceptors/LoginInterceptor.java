package com.itheima.interceptors;

import com.itheima.pojo.Result;
import com.itheima.service.impl.DailyLoginService;
import com.itheima.utils.JwtTokenService;
import com.itheima.utils.RequestUtils;
import com.itheima.utils.ThreadLocalUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class LoginInterceptor implements HandlerInterceptor {

    private final JwtTokenService jwtTokenService;

    private final DailyLoginService dailyLoginService;


    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        //获取令牌token
        String token = request.getHeader("Authorization");
        try {
            // 1. Token不能为空
            if (token == null || token.trim().isEmpty()) {
                throw new RuntimeException("Token为空");
            }

            // 2. 验证Token（含黑名单检查、签名验证、Token版本检查——封禁用户Token自动失效）
            if (!jwtTokenService.validateToken(token)) {
                throw new RuntimeException("Token已失效");
            }

            // 3. 解析Token获取Claims（validateToken已验证通过，此处必定成功）
            Map<String, Object> claims = jwtTokenService.parseToken(token);

            // 4. 检查用户状态（双重保险，validateToken中的版本检查已使封禁用户Token失效）
            String status = (String) claims.get("status");
            if ("banned".equals(status)) {
                throw new RuntimeException("用户已被封禁");
            }

            // 5. 把业务数据放入ThreadLocal中
            ThreadLocalUtil.set(claims);

            // 6. 每日登录检查（Redis SETNX保证每日仅首次触发，实际更新异步执行不阻塞请求）
            Integer userId = (Integer) claims.get("id");
            if (userId != null) {
                String clientIp = RequestUtils.getClientIp(request);
                dailyLoginService.processDailyLogin(userId, clientIp);
            }

            return true;

        } catch (Exception e) {
            //HTTP响应状态码为401
            response.setStatus(401);
            //不放行
            return false;
        }
    }


    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        //清除ThreadLocal中的数据
        ThreadLocalUtil.remove();
    }
}
