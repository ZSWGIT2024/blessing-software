package com.itheima.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * ES 搜索结果通用封装
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EsSearchResult<T> {

    /** 搜索结果列表 */
    private List<EsHit<T>> hits;

    /** 总命中数 */
    private long totalHits;

    /** 搜索耗时（毫秒） */
    private long tookMs;

    /** 搜索关键词 */
    private String keyword;

    /** 当前页码 */
    private int pageNum;

    /** 每页大小 */
    private int pageSize;

    /** 总页数 */
    private int totalPages;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EsHit<T> {
        /** ES 文档 ID */
        private String id;
        /** 文档内容 */
        private T content;
        /** 相关性分数 */
        private float score;
        /** 高亮片段（字段名 → 高亮 HTML 片段列表） */
        private Map<String, List<String>> highlights;
    }

    public static <T> EsSearchResult<T> empty(String keyword) {
        return EsSearchResult.<T>builder()
                .hits(Collections.emptyList())
                .totalHits(0)
                .tookMs(0)
                .keyword(keyword)
                .pageNum(1)
                .pageSize(20)
                .totalPages(0)
                .build();
    }
}
