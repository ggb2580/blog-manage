package com.blog.search;

import com.blog.entity.Article;
import com.blog.entity.ArticleContent;
import com.blog.entity.Category;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.CategoryMapper;
import com.blog.repository.ArticleContentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArticleSearchServiceTest {

    @Mock
    private ElasticsearchOperations elasticsearchOperations;
    @Mock
    private ArticleMapper articleMapper;
    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private ArticleContentRepository articleContentRepository;

    private ArticleSearchService service;

    @BeforeEach
    void setUp() {
        service = new ArticleSearchService(elasticsearchOperations, articleMapper, categoryMapper, articleContentRepository);

        Article spring = article(1L, "Spring Boot入门指南", "本文介绍 Spring Boot 的基本概念");
        Article vue = article(2L, "精通Vue.js开发", "深入理解Vue.js核心原理");
        lenient().when(articleMapper.selectList(any())).thenReturn(List.of(spring, vue));

        ArticleContent content = new ArticleContent();
        content.setArticleId(1L);
        content.setContentMd("# Spring\n这是 Spring 的正文");
        lenient().when(articleContentRepository.findAll()).thenReturn(List.of(content));

        Category category = new Category();
        category.setId(10L);
        category.setName("技术");
        spring.setCategoryId(10L);
        lenient().when(categoryMapper.selectById(10L)).thenReturn(category);
    }

    @Test
    void searchFallsBackToDatabaseWhenEsThrows() {
        when(elasticsearchOperations.search(any(NativeQuery.class), eq(ArticleSearchDocument.class)))
                .thenThrow(new RuntimeException("connection refused"));

        List<ArticleSearchDocument> results = service.search("spring", 1, 10);

        assertEquals(1, results.size());
        assertEquals("Spring Boot入门指南", results.get(0).getTitle());
        assertEquals("技术", results.get(0).getCategoryName());
    }

    @Test
    void searchFallsBackToDatabaseWhenEsReturnsEmpty() {
        SearchHits<ArticleSearchDocument> empty = emptySearchHits();
        when(elasticsearchOperations.search(any(NativeQuery.class), eq(ArticleSearchDocument.class)))
                .thenReturn(empty);

        List<ArticleSearchDocument> results = service.search("vue", 1, 10);

        assertEquals(1, results.size());
        assertEquals("精通Vue.js开发", results.get(0).getTitle());
    }

    @Test
    void databaseSearchMatchesContentAndPaginates() {
        when(elasticsearchOperations.search(any(NativeQuery.class), eq(ArticleSearchDocument.class)))
                .thenThrow(new RuntimeException("connection refused"));

        // "正文" 只出现在 MongoDB 的正文里，验证正文匹配
        List<ArticleSearchDocument> all = service.search("正文", 1, 10);
        assertEquals(1, all.size());
        assertEquals(1L, all.get(0).getId());

        // 不存在的关键词返回空列表
        assertTrue(service.search("不存在的关键词", 1, 10).isEmpty());
        // 页码越界不抛异常
        assertTrue(service.search("spring", 5, 10).isEmpty());
    }

    @Test
    void suggestFallsBackToDatabaseWhenEsUnavailable() {
        when(elasticsearchOperations.search(any(NativeQuery.class), eq(ArticleSearchDocument.class)))
                .thenThrow(new RuntimeException("connection refused"));

        List<String> titles = service.suggest("spring");

        assertEquals(List.of("Spring Boot入门指南"), titles);
    }

    @SuppressWarnings("unchecked")
    private static SearchHits<ArticleSearchDocument> emptySearchHits() {
        SearchHits<ArticleSearchDocument> hits = mock(SearchHits.class);
        when(hits.stream()).thenReturn(Stream.empty());
        return hits;
    }

    private static Article article(Long id, String title, String summary) {
        Article article = new Article();
        article.setId(id);
        article.setTitle(title);
        article.setSummary(summary);
        article.setStatus("published");
        article.setIsPublic(true);
        article.setViewCount(0);
        article.setCreatedAt(LocalDateTime.of(2026, 5, 13, 10, 0));
        return article;
    }
}
