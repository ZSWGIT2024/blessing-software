package com.itheima.service.impl;

import com.itheima.mapper.CommentMapper;
import com.itheima.mapper.NotificationMapper;
import com.itheima.mapper.ReportMapper;
import com.itheima.mapper.UserMapper;
import com.itheima.pojo.Comment;
import com.itheima.pojo.Notification;
import com.itheima.pojo.Report;
import com.itheima.pojo.User;
import com.itheima.service.ReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final ReportMapper reportMapper;
    private final UserMapper userMapper;
    private final CommentMapper commentMapper;
    private final NotificationMapper notificationMapper;

    @Override
    public Map<String, Object> getReportListForAdmin(Integer page, Integer size, Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();

        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 20;

        int offset = (page - 1) * size;

        try {
            String status = params != null ? (String) params.get("status") : null;
            String targetType = params != null ? (String) params.get("targetType") : null;
            Integer targetId = params != null ? (Integer) params.get("targetId") : null;

            List<Report> reports = reportMapper.findPageForAdmin(offset, size, status, targetType, targetId);

            // 丰富举报信息：附上报人用户名 + 被举报评论内容
            List<Map<String, Object>> enrichedList = new ArrayList<>();
            for (Report r : reports) {
                Map<String, Object> enriched = new HashMap<>();
                enriched.put("id", r.getId());
                enriched.put("reporterId", r.getReporterId());
                enriched.put("targetType", r.getTargetType());
                enriched.put("targetId", r.getTargetId());
                enriched.put("reason", r.getReason());
                enriched.put("status", r.getStatus());
                enriched.put("handlerId", r.getHandlerId());
                enriched.put("handleResult", r.getHandleResult());
                enriched.put("handleTime", r.getHandleTime());
                enriched.put("createTime", r.getCreateTime());

                // 查找举报人用户名
                User reporter = userMapper.findUserById(r.getReporterId());
                if (reporter != null) {
                    enriched.put("reporterName", reporter.getUsername());
                }

                // 如果目标是评论，附上评论内容及被举报人信息
                if ("comment".equals(r.getTargetType()) && r.getTargetId() != null) {
                    Comment c = commentMapper.findById(r.getTargetId());
                    if (c != null) {
                        enriched.put("commentContent", c.getContent());
                        enriched.put("commentUserId", c.getUserId());
                        User commentUser = userMapper.findUserById(c.getUserId());
                        if (commentUser != null) {
                            enriched.put("commentUserName", commentUser.getUsername());
                        }
                    }
                }

                enrichedList.add(enriched);
            }

            result.put("success", true);
            result.put("page", page);
            result.put("size", size);
            result.put("total", enrichedList.size());
            result.put("reports", enrichedList);
        } catch (Exception e) {
            log.error("获取举报列表失败", e);
            result.put("success", false);
            result.put("message", "获取举报列表失败: " + e.getMessage());
        }

        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> resolveReport(Integer reportId, Integer handlerId, String handleResult) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 查询举报记录
            Report report = reportMapper.findById(reportId);
            if (report == null) {
                result.put("success", false);
                result.put("message", "举报记录不存在");
                return result;
            }

            int updateResult = reportMapper.updateStatus(reportId, "resolved", handlerId, handleResult);
            if (updateResult <= 0) {
                result.put("success", false);
                result.put("message", "处理举报失败");
                return result;
            }

            // 如果目标是评论，发送警告通知给被举报人
            if ("comment".equals(report.getTargetType()) && report.getTargetId() != null) {
                Comment comment = commentMapper.findById(report.getTargetId());
                if (comment != null) {
                    try {
                        Notification n = new Notification();
                        n.setUserId(comment.getUserId());
                        n.setType("system");
                        n.setTitle("评论被举报处理通知");
                        n.setContent(String.format("您在作品#%d下的评论「%s」因被举报已被处理。处理结果：%s",
                                comment.getMediaId(),
                                comment.getContent() != null && comment.getContent().length() > 50
                                        ? comment.getContent().substring(0, 50) + "…" : comment.getContent(),
                                handleResult != null ? handleResult : "已处理"));
                        n.setRelatedType("comment");
                        n.setRelatedId(comment.getId());
                        notificationMapper.insert(n);
                    } catch (Exception e) {
                        log.warn("发送举报处理通知失败: userId={}", comment.getUserId(), e);
                    }
                }
            }

            log.info("管理员 {} 处理举报: reportId={}", handlerId, reportId);
            result.put("success", true);
            result.put("message", "举报已处理");
        } catch (Exception e) {
            log.error("处理举报失败", e);
            result.put("success", false);
            result.put("message", "处理举报失败: " + e.getMessage());
        }

        return result;
    }

    @Override
    public Map<String, Object> dismissReport(Integer reportId, Integer handlerId, String handleResult) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 查询举报记录
            Report report = reportMapper.findById(reportId);
            if (report == null) {
                result.put("success", false);
                result.put("message", "举报记录不存在");
                return result;
            }

            int updateResult = reportMapper.updateStatus(reportId, "dismissed", handlerId, handleResult);
            if (updateResult <= 0) {
                result.put("success", false);
                result.put("message", "驳回举报失败");
                return result;
            }

            // 可选：通知举报人其举报被驳回
            try {
                Notification n = new Notification();
                n.setUserId(report.getReporterId());
                n.setType("system");
                n.setTitle("举报处理结果");
                n.setContent(String.format("您提交的举报已审核完毕。处理结果：举报无效，已驳回。感谢您的监督。"));
                n.setRelatedType("report");
                n.setRelatedId(report.getId());
                notificationMapper.insert(n);
            } catch (Exception e) {
                log.warn("发送举报驳回通知失败: userId={}", report.getReporterId(), e);
            }

            log.info("管理员 {} 驳回举报: reportId={}", handlerId, reportId);
            result.put("success", true);
            result.put("message", "举报已驳回");
        } catch (Exception e) {
            log.error("驳回举报失败", e);
            result.put("success", false);
            result.put("message", "驳回举报失败: " + e.getMessage());
        }

        return result;
    }
}
