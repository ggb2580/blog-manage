package com.blog.search;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.entity.Article;
import com.blog.entity.ArticleContent;
import com.blog.entity.Category;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.CategoryMapper;
import com.blog.repository.ArticleContentRepository;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ArticleSearchService {

    /** ES 不可用时暂停重试的时长，避免每次搜索都卡在连接超时上 */
    private static final long ES_COOLDOWN_MS = 60_000L;

    private final ElasticsearchOperations elasticsearchOperations;
    private final ArticleMapper articleMapper;
    private final CategoryMapper categoryMapper;
    private final ArticleContentRepository articleContentRepository;

    /** ES 不可用时的冷却截止时间戳（毫秒） */
    private volatile long esRetryAfter = 0L;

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
            esRetryAfter = System.currentTimeMillis() + ES_COOLDOWN_MS;
            log.warn("ES index initialization failed, search will fall back to database: {}", e.getMessage());
        }
    }

    /**
     * 全量重建已发布文章的搜索索引：ES 后启动或索引丢失时，仅靠新增/修改时的增量同步会一直搜不到旧文章。
     */
    public int reindexAll() {
        if (!isEsReady()) return 0;
        try {
            List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                    .eq(Article::getStatus, "published")
                    .eq(Article::getIsPublic, true));
            if (articles.isEmpty()) return 0;

            Map<Long, String> contentMap = new HashMap<>();
            for (ArticleContent content : articleContentRepository.findAll()) {
                if (content.getArticleId() != null) {
                    contentMap.put(content.getArticleId(), content.getContentMd());
                }
            }

            int count = 0;
            for (Article article : articles) {
                save(toSearchDocument(article, contentMap.get(article.getId())));
                count++;
            }
            log.info("Search index rebuilt from database, {} article(s)", count);
            return count;
        } catch (Exception e) {
            log.warn("Search index rebuild failed: {}", e.getMessage());
            return 0;
        }
    }

    public void save(ArticleSearchDocument doc) {
        if (!isEsReady()) return;
        try {
            elasticsearchOperations.save(doc);
        } catch (Exception e) {
            markEsUnavailable(e);
        }
    }

    public void delete(Long id) {
        if (!isEsReady()) return;
        try {
            elasticsearchOperations.delete(id.toString(), ArticleSearchDocument.class);
        } catch (Exception e) {
            markEsUnavailable(e);
        }
    }

    public List<ArticleSearchDocument> search(String keyword, int page, int size) {
        if (isEsReady()) {
            try {
                Query query = Query.of(q -> q
                        .multiMatch(m -> m
                                .fields("title^3", "summary^2", "contentMd")
                                .query(keyword)
                        )
                );

                NativeQuery nativeQuery = NativeQuery.builder()
                        .withQuery(query)
                        .withPageable(PageRequest.of(Math.max(page - 1, 0), Math.max(size, 1)))
                        .build();

                SearchHits<ArticleSearchDocument> searchHits = elasticsearchOperations.search(nativeQuery, ArticleSearchDocument.class);

                List<ArticleSearchDocument> hits = searchHits.stream()
                        .map(SearchHit::getContent)
                        .collect(Collectors.toList());
                if (!hits.isEmpty()) return hits;
            } catch (Exception e) {
                markEsUnavailable(e);
            }
        }
        // ES 未部署、不可用或索引为空时，退回数据库按标题/摘要/正文匹配，保证搜索始终可用
        return searchByDatabase(keyword, page, size);
    }

    public List<String> suggest(String keyword) {
        if (isEsReady()) {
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

                List<String> titles = searchHits.stream()
                        .map(h -> h.getContent().getTitle())
                        .collect(Collectors.toList());
                if (!titles.isEmpty()) return titles;
            } catch (Exception e) {
                markEsUnavailable(e);
            }
        }
        return suggestByDatabase(keyword, 5);
    }

    private boolean isEsReady() {
        return System.currentTimeMillis() >= esRetryAfter;
    }

    private void markEsUnavailable(Exception e) {
        esRetryAfter = System.currentTimeMillis() + ES_COOLDOWN_MS;
        log.warn("Search failed, falling back to database for {} ms: {}", ES_COOLDOWN_MS, e.getMessage());
    }

    private List<ArticleSearchDocument> searchByDatabase(String keyword, int page, int size) {
        String kw = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        if (kw.isEmpty() || size <= 0) return Collections.emptyList();

        List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, "published")
                .eq(Article::getIsPublic, true)
                .orderByDesc(Article::getCreatedAt));
        if (articles.isEmpty()) return Collections.emptyList();

        // 一次性取出正文再匹配，避免逐篇查询 Mongo
        Map<Long, String> contentMap = new HashMap<>();
        for (ArticleContent content : articleContentRepository.findAll()) {
            if (content.getArticleId() != null) {
                contentMap.put(content.getArticleId(), content.getContentMd());
            }
        }

        List<ScoredDoc> matched = new ArrayList<>();
        for (Article article : articles) {
            int score = 0;
            if (containsIgnoreCase(article.getTitle(), kw)) score += 3;
            if (containsIgnoreCase(article.getSummary(), kw)) score += 2;
            String contentMd = contentMap.get(article.getId());
            if (containsIgnoreCase(contentMd, kw)) score += 1;
            if (score > 0) {
                matched.add(new ScoredDoc(toSearchDocument(article, contentMd), score));
            }
        }
        if (matched.isEmpty()) return Collections.emptyList();

        matched.sort(Comparator.comparingInt(ScoredDoc::score).reversed()
                .thenComparing(d -> d.doc().getCreatedAt(), Comparator.nullsLast(Comparator.reverseOrder())));

        int from = Math.min(Math.max(page - 1, 0) * size, matched.size());
        int to = Math.min(from + size, matched.size());
        return matched.subList(from, to).stream().map(ScoredDoc::doc).collect(Collectors.toList());
    }

    private List<String> suggestByDatabase(String keyword, int limit) {
        String kw = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        if (kw.isEmpty() || limit <= 0) return Collections.emptyList();

        return articleMapper.selectList(new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, "published")
                        .eq(Article::getIsPublic, true)
                        .orderByDesc(Article::getCreatedAt))
                .stream()
                .map(Article::getTitle)
                .filter(Objects::nonNull)
                .filter(title -> title.toLowerCase(Locale.ROOT).contains(kw))
                .limit(limit)
                .collect(Collectors.toList());
    }

    private ArticleSearchDocument toSearchDocument(Article article, String contentMd) {
        ArticleSearchDocument doc = new ArticleSearchDocument();
        doc.setId(article.getId());
        doc.setTitle(article.getTitle());
        doc.setSummary(article.getSummary());
        doc.setContentMd(contentMd);
        doc.setViewCount(article.getViewCount());
        doc.setCreatedAt(article.getCreatedAt());

        if (article.getCategoryId() != null) {
            Category category = categoryMapper.selectById(article.getCategoryId());
            if (category != null) doc.setCategoryName(category.getName());
        }
        return doc;
    }

    private static boolean containsIgnoreCase(String text, String lowerKeyword) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(lowerKeyword);
    }

    private record ScoredDoc(ArticleSearchDocument doc, int score) {
    }
}
