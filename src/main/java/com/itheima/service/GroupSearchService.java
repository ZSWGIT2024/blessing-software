package com.itheima.service;

import com.itheima.document.GroupDocument;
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
public class GroupSearchService {

    private final ElasticsearchOperations esOps;

    public EsSearchResult<GroupDocument> search(String keyword, int pageNum, int pageSize) {
        var queryBuilder = NativeQuery.builder();

        // 使用 bool 查询：multiMatch(分词匹配) + wildcard(模糊匹配)，任一命中即可
        queryBuilder.withQuery(q -> q
                .bool(b -> {
                    b.filter(f -> f.term(t -> t.field("isDissolved").value(false)));
                    b.must(m -> m
                            .bool(inner -> inner
                                    .should(s -> s.multiMatch(mm -> mm
                                            .fields("name^3", "description")
                                            .query(keyword)))
                                    .should(s -> s.wildcard(w -> w
                                            .field("name")
                                            .wildcard("*" + keyword + "*")
                                            .boost(1.5f)))
                                    .should(s -> s.wildcard(w -> w
                                            .field("description")
                                            .wildcard("*" + keyword + "*")))
                                    .minimumShouldMatch("1")));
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
                new HighlightField("name"),
                new HighlightField("description")
        ));
        queryBuilder.withHighlightQuery(new HighlightQuery(highlight, GroupDocument.class));

        queryBuilder.withPageable(PageRequest.of(pageNum - 1, pageSize));

        // 按成员数降序
        queryBuilder.withSort(Sort.by(Sort.Direction.DESC, "currentMembers"));

        NativeQuery query = queryBuilder.build();
        SearchHits<GroupDocument> searchHits = esOps.search(query, GroupDocument.class);

        List<EsSearchResult.EsHit<GroupDocument>> hits = new ArrayList<>();
        for (SearchHit<GroupDocument> hit : searchHits) {
            hits.add(EsSearchResult.EsHit.<GroupDocument>builder()
                    .id(hit.getId())
                    .content(hit.getContent())
                    .score(hit.getScore())
                    .highlights(extractHighlights(hit))
                    .build());
        }

        return EsSearchResult.<GroupDocument>builder()
                .hits(hits)
                .totalHits(searchHits.getTotalHits())
                .keyword(keyword)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .totalPages((int) Math.ceil((double) searchHits.getTotalHits() / pageSize))
                .build();
    }

    @SuppressWarnings("unchecked")
    private Map<String, List<String>> extractHighlights(SearchHit<GroupDocument> hit) {
        var fields = hit.getHighlightFields();
        if (fields == null || fields.isEmpty()) return Map.of();
        return (Map<String, List<String>>) (Object) fields;
    }
}
