package com.itheima.controller;

import com.itheima.annotation.RequireAdmin;
import com.itheima.mapper.CommentMapper;
import com.itheima.pojo.Result;
import com.itheima.service.CommentService;
import com.itheima.service.ReportService;
import com.itheima.utils.RequestUtils;
import com.itheima.utils.ValidationUtils;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/admin/comments")
@Validated
@RequiredArgsConstructor
public class CommentAdminController {

    private final CommentService commentService;

    private final ReportService reportService;

    private final CommentMapper commentMapper;

    /**
     * 审核评论
     */
    @RequireAdmin
    @PostMapping("/{commentId}/audit")
    public Result<?> auditComment(
            @PathVariable @NotNull @Min(1) Integer commentId,
            @RequestParam @NotNull String auditStatus,
            @RequestParam(required = false) String auditReason) {

        if (!"approved".equals(auditStatus) && !"rejected".equals(auditStatus)) {
            return Result.error("审核状态不合法");
        }
        if ("rejected".equals(auditStatus) && ValidationUtils.isEmpty(auditReason)) {
            return Result.error("审核拒绝必须填写原因");
        }
        if (auditReason != null && auditReason.length() > 500) {
            return Result.error("审核原因不能超过500字");
        }

        Integer currentUserId = RequestUtils.getCurrentUserId();
        Map<String, Object> result = commentService.auditComment(
                commentId, auditStatus, auditReason, currentUserId);
        return Boolean.TRUE.equals(result.get("success"))
                ? Result.success(result)
                : Result.error((String) result.getOrDefault("message", "审核失败"));
    }

    /**
     * 置顶/取消置顶评论
     */
    @RequireAdmin
    @PostMapping("/{commentId}/top")
    public Result<?> topComment(
            @PathVariable @NotNull @Min(1) Integer commentId,
            @RequestParam @NotNull Boolean isTop) {

        Map<String, Object> result = commentService.topComment(commentId, isTop);
        return Boolean.TRUE.equals(result.get("success"))
                ? Result.success(result)
                : Result.error((String) result.getOrDefault("message", "操作失败"));
    }

    /**
     * 管理员删除评论
     */
    @RequireAdmin
    @DeleteMapping("/{commentId}")
    public Result<?> adminDeleteComment(@PathVariable @NotNull @Min(1) Integer commentId) {

        Map<String, Object> result = commentService.adminDeleteComment(commentId);
        return Boolean.TRUE.equals(result.get("success"))
                ? Result.success(result)
                : Result.error((String) result.getOrDefault("message", "删除失败"));
    }

    /**
     * 隐藏/显示评论
     */
    @RequireAdmin
    @PostMapping("/{commentId}/status")
    public Result<?> updateCommentStatus(
            @PathVariable @NotNull @Min(1) Integer commentId,
            @RequestParam @NotNull String status) {

        if (!"active".equals(status) && !"hidden".equals(status) && !"deleted".equals(status)) {
            return Result.error("状态不合法");
        }

        if ("deleted".equals(status)) {
            Map<String, Object> result = commentService.adminDeleteComment(commentId);
            return Boolean.TRUE.equals(result.get("success"))
                    ? Result.success(result)
                    : Result.error((String) result.getOrDefault("message", "删除失败"));
        }
        // active / hidden：实际更新数据库状态
        int rows = commentMapper.updateStatus(commentId, status);
        if (rows > 0) {
            return Result.success(Map.of("message", "状态更新成功"));
        }
        return Result.error("状态更新失败，评论可能不存在");
    }

    /**
     * 获取评论列表（管理端）
     */
    @RequireAdmin
    @GetMapping
    public Result<Map<String, Object>> getCommentListForAdmin(
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer size,
            @RequestParam(required = false) Integer mediaId,
            @RequestParam(required = false) String mediaSource,
            @RequestParam(required = false) Integer userId,
            @RequestParam(required = false) String auditStatus,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {

        Map<String, Object> filters = new HashMap<>();
        if (mediaId != null) filters.put("mediaId", mediaId);
        if (mediaSource != null) filters.put("mediaSource", mediaSource);
        if (userId != null) filters.put("userId", userId);
        if (auditStatus != null) filters.put("auditStatus", auditStatus);
        if (status != null) filters.put("status", status);
        if (keyword != null && !keyword.trim().isEmpty()) filters.put("keyword", keyword.trim());

        Map<String, Object> result = commentService.getCommentListForAdmin(page, size, filters);
        return Result.success(result);
    }

    /**
     * 批量审核评论
     */
    @RequireAdmin
    @PostMapping("/batch-audit")
    public Result<?> batchAuditComments(
            @RequestParam @NotNull String commentIds,
            @RequestParam @NotNull String auditStatus,
            @RequestParam(required = false) String auditReason) {

        if (ValidationUtils.isEmpty(commentIds)) {
            return Result.error("请选择要审核的评论");
        }
        if (!"approved".equals(auditStatus) && !"rejected".equals(auditStatus)) {
            return Result.error("审核状态不合法");
        }
        if ("rejected".equals(auditStatus) && ValidationUtils.isEmpty(auditReason)) {
            return Result.error("审核拒绝必须填写原因");
        }

        String[] idArray = commentIds.split(",");
        int successCount = 0;
        int failCount = 0;
        Integer currentUserId = RequestUtils.getCurrentUserId();

        for (String idStr : idArray) {
            try {
                Integer commentId = Integer.parseInt(idStr.trim());
                if (commentId > 0) {
                    Map<String, Object> r = commentService.auditComment(
                            commentId, auditStatus, auditReason, currentUserId);
                    if (Boolean.TRUE.equals(r.get("success"))) successCount++;
                    else failCount++;
                }
            } catch (NumberFormatException e) { failCount++; }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("successCount", successCount);
        data.put("failCount", failCount);
        return Result.success(data);
    }

    /**
     * 批量删除评论
     */
    @RequireAdmin
    @DeleteMapping("/batch-delete")
    public Result<?> batchDeleteComments(@RequestParam @NotNull String commentIds) {

        if (ValidationUtils.isEmpty(commentIds)) {
            return Result.error("请选择要删除的评论");
        }

        String[] idArray = commentIds.split(",");
        int successCount = 0;
        int failCount = 0;

        for (String idStr : idArray) {
            try {
                Integer commentId = Integer.parseInt(idStr.trim());
                if (commentId > 0) {
                    Map<String, Object> r = commentService.adminDeleteComment(commentId);
                    if (Boolean.TRUE.equals(r.get("success"))) successCount++;
                    else failCount++;
                }
            } catch (NumberFormatException e) { failCount++; }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("successCount", successCount);
        data.put("failCount", failCount);
        return Result.success(data);
    }

    /**
     * 批量置顶/取消置顶评论
     */
    @RequireAdmin
    @PostMapping("/batch-top")
    public Result<?> batchTopComments(
            @RequestParam @NotNull String commentIds,
            @RequestParam @NotNull Boolean isTop) {

        if (ValidationUtils.isEmpty(commentIds)) {
            return Result.error("请选择要操作的评论");
        }

        String[] idArray = commentIds.split(",");
        int successCount = 0;
        int failCount = 0;

        for (String idStr : idArray) {
            try {
                Integer commentId = Integer.parseInt(idStr.trim());
                if (commentId > 0) {
                    Map<String, Object> r = commentService.topComment(commentId, isTop);
                    if (Boolean.TRUE.equals(r.get("success"))) successCount++;
                    else failCount++;
                }
            } catch (NumberFormatException e) { failCount++; }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("successCount", successCount);
        data.put("failCount", failCount);
        return Result.success(data);
    }

    /**
     * 获取评论统计信息
     */
    @RequireAdmin
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getCommentStatistics() {
        Map<String, Object> stats = commentService.getCommentStatistics();
        return Result.success(stats);
    }

    /**
     * 获取举报列表（支持按目标类型/目标ID过滤）
     */
    @RequireAdmin
    @GetMapping("/reports")
    public Result<?> getReportList(
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) Integer targetId) {

        Map<String, Object> params = new HashMap<>();
        if (targetType != null) params.put("targetType", targetType);
        if (targetId != null) params.put("targetId", targetId);
        if (status != null && !status.isBlank()) params.put("status", status);
        return Result.success(reportService.getReportListForAdmin(page, size, params));
    }

    /**
     * 处理举报（标记为已处理）
     */
    @RequireAdmin
    @PostMapping("/reports/{id}/resolve")
    public Result<?> resolveReport(
            @PathVariable @NotNull @Min(1) Integer id,
            @RequestParam(required = false) String handleResult) {

        Integer currentUserId = RequestUtils.getCurrentUserId();
        return Result.success(reportService.resolveReport(id, currentUserId, handleResult));
    }

    /**
     * 驳回举报
     */
    @RequireAdmin
    @PostMapping("/reports/{id}/dismiss")
    public Result<?> dismissReport(
            @PathVariable @NotNull @Min(1) Integer id,
            @RequestParam(required = false) String handleResult) {

        Integer currentUserId = RequestUtils.getCurrentUserId();
        return Result.success(reportService.dismissReport(id, currentUserId, handleResult));
    }
}
