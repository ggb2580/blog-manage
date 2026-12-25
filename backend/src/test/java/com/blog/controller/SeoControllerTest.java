package com.blog.controller;

import com.blog.entity.Article;
import com.blog.mapper.ArticleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SeoControllerTest {

    @Mock
    private ArticleMapper articleMapper;

    private SeoController controller;

    @BeforeEach
    void setUp() {
        controller = new SeoController(articleMapper);
        ReflectionTestUtils.setField(controller, "siteUrl", "https://blog.example.com/");
    }

    @Test
    void sitemap_shouldIncludePublishedArticlesAndEscapeUrl() {
        Article article = new Article();
        article.setId(42L);
        article.setUpdatedAt(LocalDateTime.of(2026, 12, 23, 10, 0));
        when(articleMapper.selectList(any())).thenReturn(List.of(article));

        String xml = controller.sitemap();
        assertTrue(xml.contains("<loc>https://blog.example.com/</loc>"));
        assertTrue(xml.contains("<loc>https://blog.example.com/articles/42</loc>"));
        assertTrue(xml.contains("<lastmod>2026-12-23</lastmod>"));
    }

    @Test
    void robots_shouldPointToSitemap() {
        String robots = controller.robots();
        assertTrue(robots.contains("User-agent: *"));
        assertTrue(robots.contains("Disallow: /api/admin/"));
        assertTrue(robots.contains("Disallow: /api/auth/"));
        assertTrue(robots.contains("Sitemap: https://blog.example.com/sitemap.xml"));
    }

    @Test
    void sitemap_shouldIncludeStaticPagesAndSluggedArticles() {
        Article article = new Article();
        article.setId(18L);
        article.setSlug("redis-lua-rate-limit");
        article.setUpdatedAt(LocalDateTime.of(2026, 12, 23, 10, 0));
        when(articleMapper.selectList(any())).thenReturn(List.of(article));

        String xml = controller.sitemap();
        assertTrue(xml.contains("<loc>https://blog.example.com/blog</loc>"));
        assertTrue(xml.contains("<loc>https://blog.example.com/guestbook</loc>"));
        assertTrue(xml.contains("<loc>https://blog.example.com/links</loc>"));
        assertTrue(xml.contains("<loc>https://blog.example.com/posts/redis-lua-rate-limit</loc>"));
        assertFalse(xml.contains("https://blog.example.com//"));
    }
}
