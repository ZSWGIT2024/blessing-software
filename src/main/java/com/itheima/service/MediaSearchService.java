package com.itheima.service;

import com.itheima.document.MediaDocument;
import com.itheima.dto.EsSearchResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.HighlightQuery;
import org.springframework.data.elasticsearch.core.query.highlight.Highlight;
import org.springframework.data.elasticsearch.core.query.highlight.HighlightField;
import org.springframework.data.elasticsearch.core.query.highlight.HighlightParameters;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class MediaSearchService {

    private final ElasticsearchOperations esOps;

    public EsSearchResult<MediaDocument> search(String keyword, String mediaSource,
                                                  String mediaType, String category,
                                                  String status, Boolean isPublic,
                                                  String orderBy, int pageNum, int pageSize,
                                                  String firstLetter) {

        var queryBuilder = NativeQuery.builder();

        queryBuilder.withQuery(q -> q
                .bool(b -> {
                    // 有首字母过滤器时，使用 match_all + filter（不需要 full-text keyword）
                    if (firstLetter != null && !firstLetter.isEmpty()) {
                        b.must(m -> m.matchAll(ma -> ma));
                    } else {
                        b.must(m -> m
                                .multiMatch(mm -> mm
                                        .fields("filename", "description", "category")
                                        .query(keyword)));
                    }
                    if (firstLetter != null && !firstLetter.isEmpty()) {
                        b.filter(f -> f.term(t -> t.field("titleFirstLetter").value(firstLetter)));
                    }
                    if (mediaSource != null && !mediaSource.isEmpty()) {
                        b.filter(f -> f.term(t -> t.field("mediaSource").value(mediaSource)));
                    }
                    if (mediaType != null && !mediaType.isEmpty()) {
                        b.filter(f -> f.term(t -> t.field("mediaType").value(mediaType)));
                    }
                    if (category != null && !category.isEmpty()) {
                        b.filter(f -> f.term(t -> t.field("category").value(category)));
                    }
                    if (status != null && !status.isEmpty()) {
                        b.filter(f -> f.term(t -> t.field("status").value(status)));
                    }
                    if (isPublic != null) {
                        b.filter(f -> f.term(t -> t.field("isPublic").value(isPublic)));
                    }
                    return b;
                }));

        // 高亮配置
        HighlightParameters params = HighlightParameters.builder()
                .withPreTags("<em class=\"highlight\">")
                .withPostTags("</em>")
                .withFragmentSize(100)
                .withNumberOfFragments(1)
                .withNoMatchSize(0)
                .build();

        Highlight highlight = new Highlight(params, List.of(
                new HighlightField("filename"),
                new HighlightField("description"),
                new HighlightField("category")
        ));
        queryBuilder.withHighlightQuery(new HighlightQuery(highlight, MediaDocument.class));

        // 分页
        queryBuilder.withPageable(PageRequest.of(pageNum - 1, pageSize));

        // 排序
        if (orderBy != null && !"score".equals(orderBy)) {
            String field = switch (orderBy) {
                case "uploadTime", "upload_time" -> "uploadTime";
                case "viewCount", "view_count" -> "viewCount";
                case "likeCount", "like_count" -> "likeCount";
                default -> "uploadTime";
            };
            queryBuilder.withSort(Sort.by(Sort.Direction.DESC, field));
        }

        NativeQuery query = queryBuilder.build();
        SearchHits<MediaDocument> searchHits = esOps.search(query, MediaDocument.class);

        List<EsSearchResult.EsHit<MediaDocument>> hits = new ArrayList<>();
        for (SearchHit<MediaDocument> hit : searchHits) {
            hits.add(EsSearchResult.EsHit.<MediaDocument>builder()
                    .id(hit.getId())
                    .content(hit.getContent())
                    .score(hit.getScore())
                    .highlights(extractHighlights(hit))
                    .build());
        }

        return EsSearchResult.<MediaDocument>builder()
                .hits(hits)
                .totalHits(searchHits.getTotalHits())
                .keyword(keyword)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .totalPages((int) Math.ceil((double) searchHits.getTotalHits() / pageSize))
                .build();
    }

    /**
     * 搜索建议：对 filename 做前缀匹配 + description 模糊匹配
     * @return 去重的建议文本列表（最多 limit 条）
     */
    public List<String> suggest(String keyword, String mediaSource, int limit) {
        var queryBuilder = NativeQuery.builder();

        queryBuilder.withQuery(q -> q
                .bool(b -> {
                    // filename/description 用 text 分词匹配（与 IK 中文分析器兼容）
                    b.must(m -> m
                            .multiMatch(mm -> mm
                                    .fields("filename", "description")
                                    .query(keyword)));
                    if (mediaSource != null && !mediaSource.isEmpty()) {
                        b.filter(f -> f.term(t -> t.field("mediaSource").value(mediaSource)));
                    }
                    return b;
                }));

        queryBuilder.withPageable(PageRequest.of(0, limit * 3));

        NativeQuery query = queryBuilder.build();
        SearchHits<MediaDocument> hits = esOps.search(query, MediaDocument.class);

        // 提取 filename 和 category 作为建议文本，去重
        java.util.LinkedHashSet<String> suggestions = new java.util.LinkedHashSet<>();
        for (SearchHit<MediaDocument> hit : hits) {
            MediaDocument doc = hit.getContent();
            if (doc.getFilename() != null && suggestions.size() < limit) {
                suggestions.add(doc.getFilename());
            }
            if (doc.getCategory() != null && suggestions.size() < limit) {
                suggestions.add(doc.getCategory());
            }
        }

        return new ArrayList<>(suggestions).stream().limit(limit).toList();
    }

    @SuppressWarnings("unchecked")
    private Map<String, List<String>> extractHighlights(SearchHit<MediaDocument> hit) {
        var fields = hit.getHighlightFields();
        if (fields == null || fields.isEmpty()) return Map.of();
        return (Map<String, List<String>>) (Object) fields;
    }
}
