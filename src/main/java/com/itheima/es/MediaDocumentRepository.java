package com.itheima.es;

import com.itheima.document.MediaDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MediaDocumentRepository extends ElasticsearchRepository<MediaDocument, String> {

    List<MediaDocument> findByMediaSource(String mediaSource);

    void deleteByMediaSource(String mediaSource);
}
