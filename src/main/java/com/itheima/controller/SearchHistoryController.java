package com.itheima.controller;

import com.itheima.pojo.Result;
import com.itheima.pojo.UserSearchHistory;
import com.itheima.service.SearchHistoryService;
import com.itheima.utils.ThreadLocalUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/search-history")
@RequiredArgsConstructor
public class SearchHistoryController {

    private final SearchHistoryService searchHistoryService;

    /** 获取当前用户最近20条搜索历史 */
    @GetMapping("/list")
    public Result<List<UserSearchHistory>> getHistory() {
        Integer userId = getCurrentUserId();
        List<UserSearchHistory> history = searchHistoryService.getUserHistory(userId, 20);
        return Result.success(history);
    }

    /** 保存一条搜索关键词 */
    @PostMapping("/save")
    public Result<Void> saveKeyword(@RequestBody Map<String, String> body) {
        Integer userId = getCurrentUserId();
        String keyword = body.get("keyword");
        if (keyword == null || keyword.trim().isEmpty()) {
            return Result.error("关键词不能为空");
        }
        searchHistoryService.saveKeyword(userId, keyword);
        return Result.success();
    }

    /** 清空当前用户全部搜索历史 */
    @DeleteMapping("/clear")
    public Result<Void> clearHistory() {
        Integer userId = getCurrentUserId();
        searchHistoryService.clearHistory(userId);
        return Result.success();
    }

    private Integer getCurrentUserId() {
        Map<String, Object> claims = ThreadLocalUtil.get();
        return (Integer) claims.get("id");
    }
}
