package com.itheima.controller;

import com.itheima.annotation.RequireAdmin;
import com.itheima.pojo.Result;
import com.itheima.pojo.WelcomePage;
import com.itheima.service.WelcomePageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 欢迎页面 - 管理员接口
 */
@RestController
@RequestMapping("/admin/welcomePage")
@RequiredArgsConstructor
public class AdminWelcomePageController {

    private final WelcomePageService welcomePageService;

    /** 查全部记录 */
    @RequireAdmin
    @GetMapping("/list")
    public Result<List<WelcomePage>> list() {
        return Result.success(welcomePageService.findAll());
    }

    /** 查单条 */
    @RequireAdmin
    @GetMapping("/{id}")
    public Result<WelcomePage> getInfo(@PathVariable Long id) {
        WelcomePage wp = welcomePageService.findById(id);
        if (wp == null) return Result.error("记录不存在");
        return Result.success(wp);
    }

    /** 新增 */
    @RequireAdmin
    @PostMapping
    public Result add(@RequestBody WelcomePage wp) {
        welcomePageService.add(wp);
        return Result.success();
    }

    /** 更新 */
    @RequireAdmin
    @PutMapping
    public Result update(@RequestBody WelcomePage wp) {
        welcomePageService.update(wp);
        return Result.success();
    }

    /** 启用指定配置（自动禁用其他） */
    @RequireAdmin
    @PostMapping("/{id}/activate")
    public Result activate(@PathVariable Long id) {
        welcomePageService.activate(id);
        return Result.success();
    }
}
