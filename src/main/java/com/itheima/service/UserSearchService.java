package com.itheima.service;

import com.itheima.document.UserDocument;
import com.itheima.dto.EsSearchResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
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
public class UserSearchService {

    private final ElasticsearchOperations esOps;

    public EsSearchResult<UserDocument> search(String keyword, String status, Integer vipType,
                                                 Integer minLevel, Integer maxLevel,
                                                 int pageNum, int pageSize) {
        var queryBuilder = NativeQuery.builder();

        queryBuilder.withQuery(q -> q
                .bool(b -> {
                    b.must(m -> m
                            .multiMatch(mm -> mm
                                    .fields("username^3", "nickname^3", "phone", "email")
                                    .query(keyword)));
                    if (status != null && !status.isEmpty()) {
                        b.filter(f -> f.term(t -> t.field("status").value(status)));
                    }
                    if (vipType != null) {
                        b.filter(f -> f.term(t -> t.field("vipType").value(vipType)));
                    }
                    if (minLevel != null && maxLevel != null) {
                        b.filter(f -> f.range(r -> r
                                .field("level")
                                .gte(co.elastic.clients.json.JsonData.of(minLevel))
                                .lte(co.elastic.clients.json.JsonData.of(maxLevel))));
                    } else if (minLevel != null) {
                        b.filter(f -> f.range(r -> r
                                .field("level")
                                .gte(co.elastic.clients.json.JsonData.of(minLevel))));
                    } else if (maxLevel != null) {
                        b.filter(f -> f.range(r -> r
                                .field("level")
                                .lte(co.elastic.clients.json.JsonData.of(maxLevel))));
                    }
                    return b;
                }));

        // 高亮配置
        HighlightParameters params = HighlightParameters.builder()
                .withPreTags("<em class=\"highlight\">")
                .withPostTags("</em>")
                .withFragmentSize(50)
                .withNumberOfFragments(1)
                .withNoMatchSize(0)
                .build();

        Highlight highlight = new Highlight(params, List.of(
                new HighlightField("username"),
                new HighlightField("nickname"),
                new HighlightField("phone"),
                new HighlightField("email")
        ));
        queryBuilder.withHighlightQuery(new HighlightQuery(highlight, UserDocument.class));

        queryBuilder.withPageable(PageRequest.of(pageNum - 1, pageSize));

        NativeQuery query = queryBuilder.build();
        SearchHits<UserDocument> searchHits = esOps.search(query, UserDocument.class);

        List<EsSearchResult.EsHit<UserDocument>> hits = new ArrayList<>();
        for (SearchHit<UserDocument> hit : searchHits) {
            hits.add(EsSearchResult.EsHit.<UserDocument>builder()
                    .id(hit.getId())
                    .content(hit.getContent())
                    .score(hit.getScore())
                    .highlights(extractHighlights(hit))
                    .build());
        }

        return EsSearchResult.<UserDocument>builder()
                .hits(hits)
                .totalHits(searchHits.getTotalHits())
                .keyword(keyword)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .totalPages((int) Math.ceil((double) searchHits.getTotalHits() / pageSize))
                .build();
    }

    @SuppressWarnings("unchecked")
    private Map<String, List<String>> extractHighlights(SearchHit<UserDocument> hit) {
        var fields = hit.getHighlightFields();
        if (fields == null || fields.isEmpty()) return Map.of();
        return (Map<String, List<String>>) (Object) fields;
    }
}
