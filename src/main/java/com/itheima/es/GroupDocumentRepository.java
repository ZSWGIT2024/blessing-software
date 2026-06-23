package com.itheima.es;

import com.itheima.document.GroupDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroupDocumentRepository extends ElasticsearchRepository<GroupDocument, Long> {

    List<GroupDocument> findByIsDissolved(Boolean isDissolved);
}
