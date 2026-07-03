package com.itheima.controller;

import com.itheima.pojo.AboutMe;
import com.itheima.pojo.Result;
import com.itheima.service.AboutMeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 关于我 - 公开接口（无需登录）
 */
@RestController
@RequestMapping("/aboutMe")
@RequiredArgsConstructor
public class AboutMeController {

    private final AboutMeService aboutMeService;

    /**
     * 获取已确认的打赏列表（分页）
     */
    @GetMapping("/donations")
    public Result<Map<String, Object>> getDonations(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        Map<String, Object> result = aboutMeService.findConfirmedPage(pageNum, pageSize);
        return Result.success(result);
    }

    /**
     * 获取最新打赏（前5条）
     */
    @GetMapping("/donations/latest")
    public Result<List<AboutMe>> getLatestDonations() {
        List<AboutMe> list = aboutMeService.findLatest(5);
        return Result.success(list);
    }
}
