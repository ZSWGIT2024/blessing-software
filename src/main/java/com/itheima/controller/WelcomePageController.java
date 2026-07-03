package com.itheima.controller;

import com.itheima.pojo.Result;
import com.itheima.pojo.WelcomePage;
import com.itheima.service.WelcomePageDismissService;
import com.itheima.service.WelcomePageService;
import com.itheima.utils.ThreadLocalUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 欢迎页面 - 公开接口
 */
@RestController
@RequestMapping("/welcomePage")
@RequiredArgsConstructor
public class WelcomePageController {

    private final WelcomePageService welcomePageService;
    private final WelcomePageDismissService welcomePageDismissService;

    /** 获取当前启用的欢迎页配置 */
    @GetMapping("/active")
    public Result<WelcomePage> getActive() {
        WelcomePage wp = welcomePageService.findActive();
        return Result.success(wp);
    }

    /** 检查当前用户今天是否已点击"不再展示" */
    @GetMapping("/dismiss/today")
    public Result<Boolean> checkDismissToday() {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");
        boolean dismissed = welcomePageDismissService.isDismissedToday(userId);
        return Result.success(dismissed);
    }

    /** 当前用户点击"今天不再展示" */
    @PostMapping("/dismiss")
    public Result dismissToday() {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Integer userId = (Integer) claims.get("id");
        welcomePageDismissService.dismissToday(userId);
        return Result.success();
    }
}
