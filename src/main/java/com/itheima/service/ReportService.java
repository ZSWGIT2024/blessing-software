package com.itheima.service;

import com.itheima.pojo.Report;

import java.util.Map;

public interface ReportService {

    /**
     * 管理员：分页查询举报列表
     */
    Map<String, Object> getReportListForAdmin(Integer page, Integer size, Map<String, Object> params);

    /**
     * 管理员：处理举报（标记为已处理）
     */
    Map<String, Object> resolveReport(Integer reportId, Integer handlerId, String handleResult);

    /**
     * 管理员：驳回举报
     */
    Map<String, Object> dismissReport(Integer reportId, Integer handlerId, String handleResult);
}
