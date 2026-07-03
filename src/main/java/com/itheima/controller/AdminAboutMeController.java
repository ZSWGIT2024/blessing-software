package com.itheima.controller;

import com.itheima.annotation.RequireAdmin;
import com.itheima.pojo.AboutMe;
import com.itheima.pojo.Result;
import com.itheima.service.AboutMeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 关于我 - 管理员接口
 */
@RestController
@RequestMapping("/admin/aboutMe")
@RequiredArgsConstructor
public class AdminAboutMeController {

    private final AboutMeService aboutMeService;

    /**
     * 分页查询所有打赏记录
     */
    @RequireAdmin
    @GetMapping("/list")
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        Map<String, Object> result = aboutMeService.findAdminPage(pageNum, pageSize, keyword, status);
        return Result.success(result);
    }

    /**
     * 根据ID查询
     */
    @RequireAdmin
    @GetMapping("/{id}")
    public Result<AboutMe> getInfo(@PathVariable Long id) {
        AboutMe aboutMe = aboutMeService.findById(id);
        if (aboutMe == null) {
            return Result.error("记录不存在");
        }
        return Result.success(aboutMe);
    }

    /**
     * 新增打赏记录
     */
    @RequireAdmin
    @PostMapping
    public Result add(@RequestBody AboutMe aboutMe) {
        aboutMeService.add(aboutMe);
        return Result.success();
    }

    /**
     * 更新打赏记录
     */
    @RequireAdmin
    @PutMapping
    public Result update(@RequestBody AboutMe aboutMe) {
        aboutMeService.update(aboutMe);
        return Result.success();
    }

    /**
     * 删除打赏记录
     */
    @RequireAdmin
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        aboutMeService.deleteById(id);
        return Result.success();
    }
}
