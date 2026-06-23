package com.itheima.controller;

import com.itheima.annotation.RequireAdmin;
import com.itheima.pojo.PageBean;
import com.itheima.pojo.Result;
import com.itheima.service.AdminChatService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/admin/chat")
@Validated
@RequiredArgsConstructor
public class AdminChatController {

    private final AdminChatService adminChatService;

    /**
     * 获取世界聊天消息列表（分页 + 条件查询）
     */
    @RequireAdmin
    @GetMapping("/world")
    public Result<PageBean<?>> getWorldMessages(
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer size,
            @RequestParam(required = false) String contentType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean isDeleted,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {

        Map<String, Object> filters = new HashMap<>();
        if (contentType != null && !contentType.isEmpty()) filters.put("contentType", contentType);
        if (keyword != null && !keyword.trim().isEmpty()) filters.put("keyword", keyword.trim());
        if (isDeleted != null) filters.put("isDeleted", isDeleted);
        if (startDate != null && !startDate.isEmpty()) filters.put("startDate", startDate);
        if (endDate != null && !endDate.isEmpty()) filters.put("endDate", endDate);

        return Result.success(adminChatService.getWorldMessages(page, size, filters));
    }

    /**
     * 软删除世界聊天消息
     */
    @RequireAdmin
    @DeleteMapping("/world/{messageId}")
    public Result<?> deleteWorldMessage(@PathVariable String messageId) {
        boolean ok = adminChatService.softDeleteWorldMessage(messageId);
        return ok ? Result.success("删除成功") : Result.error("删除失败，消息可能不存在");
    }

    /**
     * 获取私聊消息列表（分页 + 条件查询）
     */
    @RequireAdmin
    @GetMapping("/private")
    public Result<PageBean<?>> getPrivateMessages(
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer size,
            @RequestParam(required = false) String contentType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String chatType,
            @RequestParam(required = false) Boolean isDeleted,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {

        Map<String, Object> filters = new HashMap<>();
        if (contentType != null && !contentType.isEmpty()) filters.put("contentType", contentType);
        if (keyword != null && !keyword.trim().isEmpty()) filters.put("keyword", keyword.trim());
        if (chatType != null && !chatType.isEmpty()) filters.put("chatType", chatType);
        if (isDeleted != null) filters.put("isDeleted", isDeleted);
        if (startDate != null && !startDate.isEmpty()) filters.put("startDate", startDate);
        if (endDate != null && !endDate.isEmpty()) filters.put("endDate", endDate);

        return Result.success(adminChatService.getPrivateMessages(page, size, filters));
    }

    /**
     * 软删除私聊消息
     */
    @RequireAdmin
    @DeleteMapping("/private/{messageId}")
    public Result<?> deletePrivateMessage(@PathVariable String messageId) {
        boolean ok = adminChatService.softDeletePrivateMessage(messageId);
        return ok ? Result.success("删除成功") : Result.error("删除失败，消息可能不存在");
    }

    /**
     * 获取群聊消息列表（分页 + 条件查询）
     */
    @RequireAdmin
    @GetMapping("/group")
    public Result<PageBean<?>> getGroupMessages(
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer size,
            @RequestParam(required = false) String contentType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String groupId,
            @RequestParam(required = false) Boolean isDeleted,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {

        Map<String, Object> filters = new HashMap<>();
        if (contentType != null && !contentType.isEmpty()) filters.put("contentType", contentType);
        if (keyword != null && !keyword.trim().isEmpty()) filters.put("keyword", keyword.trim());
        if (groupId != null && !groupId.isEmpty()) filters.put("groupId", groupId);
        if (isDeleted != null) filters.put("isDeleted", isDeleted);
        if (startDate != null && !startDate.isEmpty()) filters.put("startDate", startDate);
        if (endDate != null && !endDate.isEmpty()) filters.put("endDate", endDate);

        return Result.success(adminChatService.getGroupMessages(page, size, filters));
    }

    /**
     * 软删除群聊消息
     */
    @RequireAdmin
    @DeleteMapping("/group/{messageId}")
    public Result<?> deleteGroupMessage(@PathVariable String messageId) {
        boolean ok = adminChatService.softDeleteGroupMessage(messageId);
        return ok ? Result.success("删除成功") : Result.error("删除失败，消息可能不存在");
    }

    /**
     * 获取聊天统计概览
     */
    @RequireAdmin
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics() {
        return Result.success(adminChatService.getChatStatistics());
    }
}
