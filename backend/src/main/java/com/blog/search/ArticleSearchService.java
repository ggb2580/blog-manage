package com.blog.search;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ArticleSearchService {

    private final ElasticsearchOperations elasticsearchOperations;

    @PostConstruct
    public void init() {
        try {
            IndexOperations indexOps = elasticsearchOperations.indexOps(ArticleSearchDocument.class);
            if (!indexOps.exists()) {
                boolean created = indexOps.create();
                if (created) {
                    boolean mapped = indexOps.putMapping(indexOps.createMapping());
                    log.info("ES index 'articles' created: {}, mapping applied: {}", created, mapped);
                }
            } else {
                log.info("ES index 'articles' already exists");
            }
        } catch (Exception e) {
            log.warn("ES index initialization failed, search will return empty results: {}", e.getMessage());
        }
    }

    public void save(ArticleSearchDocument doc) {
        try {
            elasticsearchOperations.save(doc);
        } catch (Exception e) {
            // ES not available, skip indexing
        }
    }

    public void delete(Long id) {
        try {
            elasticsearchOperations.delete(id.toString(), ArticleSearchDocument.class);
        } catch (Exception e) {
            // ES not available, skip deletion
        }
    }

    public List<ArticleSearchDocument> search(String keyword, int page, int size) {
        try {
            Query query = Query.of(q -> q
                    .multiMatch(m -> m
                            .fields("title^3", "summary^2", "contentMd")
                            .query(keyword)
                    )
            );

            NativeQuery nativeQuery = NativeQuery.builder()
                    .withQuery(query)
                    .withPageable(PageRequest.of(page - 1, size))
                    .build();

            SearchHits<ArticleSearchDocument> searchHits = elasticsearchOperations.search(nativeQuery, ArticleSearchDocument.class);

            return searchHits.stream()
                    .map(SearchHit::getContent)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("Search failed: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    public List<String> suggest(String keyword) {
        try {
            Query query = Query.of(q -> q
                    .matchPhrasePrefix(m -> m
                            .field("title")
                            .query(keyword)
                    )
            );

            NativeQuery nativeQuery = NativeQuery.builder()
                    .withQuery(query)
                    .withPageable(PageRequest.of(0, 5))
                    .build();

            SearchHits<ArticleSearchDocument> searchHits = elasticsearchOperations.search(nativeQuery, ArticleSearchDocument.class);

            return searchHits.stream()
                    .map(h -> h.getContent().getTitle())
                    .collect(Collectors.toList());
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
