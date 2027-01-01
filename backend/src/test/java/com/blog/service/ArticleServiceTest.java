package com.blog.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.mockito.ArgumentCaptor;

import com.blog.dto.ArticleRequest;
import com.blog.dto.ArticleResponse;
import com.blog.entity.Article;
import com.blog.entity.ArticleContent;
import com.blog.entity.ArticleRevision;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.ArticleRevisionMapper;
import com.blog.mapper.ArticleTagMapper;
import com.blog.mapper.CategoryMapper;
import com.blog.mapper.TagMapper;
import com.blog.repository.ArticleContentRepository;
import com.blog.search.ArticleSearchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArticleServiceTest {

    @Mock
    private ArticleMapper articleMapper;
    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private TagMapper tagMapper;
    @Mock
    private ArticleTagMapper articleTagMapper;
    @Mock
    private ArticleRevisionMapper articleRevisionMapper;
    @Mock
    private ArticleContentRepository articleContentRepository;
    @Mock
    private ArticleSearchService searchService;
    @Mock
    private ViewCountService viewCountService;

    private ArticleService service;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Article.class);
    }

    @Test
    void adminArticleListSupportsKeywordCategoryAndSort() {
        when(articleMapper.selectPage(any(Page.class), any())).thenReturn(new Page<>());

        service.getAllArticles(1, 10, "published", "  Spring ", 3L, "viewCount", "asc");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaQueryWrapper<Article>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(articleMapper).selectPage(any(Page.class), captor.capture());
        String sql = captor.getValue().getSqlSegment();
        assertTrue(sql.contains("LIKE"));
        assertTrue(sql.contains("category_id"));
        assertTrue(sql.toLowerCase().contains("order by view_count asc"));
        assertTrue(captor.getValue().getParamNameValuePairs().values().stream()
                .anyMatch(v -> String.valueOf(v).contains("%Spring%")));
    }

    @BeforeEach
    void setUp() {
        service = new ArticleService(articleMapper, categoryMapper, tagMapper, articleTagMapper,
                articleRevisionMapper, articleContentRepository, searchService, viewCountService);
        lenient().when(viewCountService.getViewCount(anyLong())).thenReturn(0);
    }

    @Test
    void recycleBinFiltersByKeywordAndDeletedAt() {
        when(articleMapper.selectPage(any(Page.class), any())).thenReturn(new Page<>());

        service.getRecycleBin(1, 20, "  Redis  ");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaQueryWrapper<Article>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(articleMapper).selectPage(any(Page.class), captor.capture());
        String sql = captor.getValue().getSqlSegment();
        assertTrue(sql.contains("deleted_at IS NOT NULL"));
        assertTrue(sql.contains("LIKE"));
        assertTrue(captor.getValue().getParamNameValuePairs().values().stream()
                .anyMatch(v -> String.valueOf(v).contains("%Redis%")));
    }

    @Test
    void createWritesContentToBothMysqlAndMongo() {
        ArticleRequest request = request("测试文章", "# 正文内容");
        when(articleContentRepository.findByArticleId(anyLong())).thenReturn(Optional.empty());
        doAnswer(invocation -> {
            ((Article) invocation.getArgument(0)).setId(1L);
            return 1;
        }).when(articleMapper).insert(any(Article.class));

        service.create(request);

        // MySQL 冗余：insert 的 article 带上正文
        org.mockito.ArgumentCaptor<Article> captor = org.mockito.ArgumentCaptor.forClass(Article.class);
        verify(articleMapper).insert(captor.capture());
        assertEquals("# 正文内容", captor.getValue().getContentMd());
        // MongoDB 主存储：save 被调用
        verify(articleContentRepository).save(any(ArticleContent.class));
    }

    @Test
    void createDoesNotFailWhenMongoWriteThrows() {
        ArticleRequest request = request("测试文章", "# 正文内容");
        when(articleContentRepository.findByArticleId(1L)).thenThrow(new RuntimeException("mongo down"));
        doAnswer(invocation -> {
            ((Article) invocation.getArgument(0)).setId(1L);
            return 1;
        }).when(articleMapper).insert(any(Article.class));

        ArticleResponse response = service.create(request);

        assertNotNull(response);
        // MySQL 冗余写入仍完成：insert 成功即视为正文已冗余保存
        verify(articleMapper).insert(any(Article.class));
    }

    @Test
    void updateWritesContentToMysqlViaDedicatedStatement() {
        Article existing = article(1L);
        when(articleMapper.selectById(1L)).thenReturn(existing);
        ArticleRequest request = request("更新标题", "# 新正文");
        when(articleContentRepository.findByArticleId(1L)).thenReturn(Optional.empty());

        service.update(1L, request);

        verify(articleMapper).updateContentMd(eq(1L), eq("# 新正文"));
        verify(articleContentRepository).save(any(ArticleContent.class));
    }

    @Test
    void getByIdFallsBackToMysqlWhenMongoHasNoContent() {
        Article article = article(1L);
        when(articleMapper.selectOne(any())).thenReturn(article);
        when(articleContentRepository.findByArticleId(1L)).thenReturn(Optional.empty());
        when(articleMapper.selectContentMdById(1L)).thenReturn("# MySQL 兜底正文");

        ArticleResponse response = service.getById(1L);

        assertEquals("# MySQL 兜底正文", response.getContentMd());
        verify(articleMapper).selectContentMdById(1L);
    }

    @Test
    void getByIdFallsBackToMysqlWhenMongoThrows() {
        Article article = article(1L);
        when(articleMapper.selectOne(any())).thenReturn(article);
        when(articleContentRepository.findByArticleId(1L)).thenThrow(new RuntimeException("mongo down"));
        when(articleMapper.selectContentMdById(1L)).thenReturn("# MySQL 兜底正文");

        ArticleResponse response = service.getById(1L);

        assertEquals("# MySQL 兜底正文", response.getContentMd());
    }

    @Test
    void getByIdPrefersMongoContentWhenAvailable() {
        Article article = article(1L);
        when(articleMapper.selectOne(any())).thenReturn(article);
        ArticleContent content = new ArticleContent();
        content.setArticleId(1L);
        content.setContentMd("# MongoDB 正文");
        when(articleContentRepository.findByArticleId(1L)).thenReturn(Optional.of(content));

        ArticleResponse response = service.getById(1L);

        assertEquals("# MongoDB 正文", response.getContentMd());
        verify(articleMapper, never()).selectContentMdById(anyLong());
    }

    @Test
    void getNeighbors_shouldReturnPreviousAndNext() {
        Article current = article(2L);
        current.setCreatedAt(java.time.LocalDateTime.of(2026, 12, 23, 10, 0));
        Article prev = article(1L);
        prev.setTitle("上一篇");
        Article next = article(3L);
        next.setTitle("下一篇");
        when(articleMapper.selectOne(any())).thenReturn(current);
        when(articleMapper.selectPrevious(eq(2L), any())).thenReturn(prev);
        when(articleMapper.selectNext(eq(2L), any())).thenReturn(next);

        var result = service.getNeighbors(2L);
        assertEquals(1L, result.getPrevious().getId());
        assertEquals("上一篇", result.getPrevious().getTitle());
        assertEquals(3L, result.getNext().getId());
        assertEquals("下一篇", result.getNext().getTitle());
    }

    @Test
    void softDeleteMovesArticleToRecycleBinAndRestores() {
        Article article = article(1L);
        when(articleMapper.selectById(1L)).thenReturn(article);

        service.softDelete(1L);
        assertNotNull(article.getDeletedAt());
        verify(searchService).delete(1L);

        service.restore(1L);
        assertEquals(null, article.getDeletedAt());
    }

    @Test
    void publishScheduledArticlesPublishesDueArticles() {
        Article due = article(1L);
        due.setStatus("scheduled");
        due.setPublishAt(java.time.LocalDateTime.now().minusMinutes(1));
        when(articleMapper.selectList(any())).thenReturn(java.util.List.of(due));
        when(articleContentRepository.findByArticleId(1L)).thenReturn(Optional.empty());
        when(articleMapper.selectContentMdById(1L)).thenReturn("# 正文");

        service.publishScheduledArticles();

        assertEquals("published", due.getStatus());
        verify(articleMapper).updateById(due);
    }

    @Test
    void relatedArticlesFillsWithSharedTagArticles() {
        Article current = article(1L);
        current.setCategoryId(1L);
        Article sameCategory = article(2L);
        Article tagged = article(3L);
        when(articleMapper.selectById(1L)).thenReturn(current);
        when(articleMapper.selectList(any())).thenReturn(java.util.List.of(sameCategory), java.util.List.of(tagged));

        com.blog.entity.ArticleTag tag = new com.blog.entity.ArticleTag();
        tag.setArticleId(1L);
        tag.setTagId(10L);
        com.blog.entity.ArticleTag other = new com.blog.entity.ArticleTag();
        other.setArticleId(3L);
        other.setTagId(10L);
        when(articleTagMapper.selectList(any()))
                .thenReturn(java.util.List.of(tag), java.util.List.of(other));

        java.util.List<ArticleResponse> related = service.getRelatedArticles(1L, 2);
        assertEquals(2, related.size());
        assertEquals(2L, related.get(0).getId());
        assertEquals(3L, related.get(1).getId());
    }

    @Test
    void publicArticleListDoesNotLoadContent() {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Article> page =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 10, 1);
        page.setRecords(java.util.List.of(article(1L)));
        when(articleMapper.selectPage(any(), any())).thenReturn(page);

        var result = service.getPublicArticles(1, 10, null, null);

        assertEquals(1, result.getRecords().size());
        assertNull(result.getRecords().get(0).getContentMd());
        verifyNoInteractions(articleContentRepository);
        verify(articleMapper, never()).selectContentMdById(anyLong());
    }

    @Test
    void batchUpdateRejectsEmptyOrInvalidAction() {
        assertThrows(IllegalArgumentException.class, () -> service.batchUpdate(java.util.List.of(), "pin"));
        assertThrows(IllegalArgumentException.class, () -> service.batchUpdate(java.util.List.of(1L), "unknown"));
    }

    @Test
    void batchUpdateSupportsPrivateAndFeaturedActions() {
        Article article = new Article();
        article.setId(1L);
        article.setStatus("published");
        article.setIsFeatured(false);
        when(articleMapper.selectById(1L)).thenReturn(article);

        service.batchUpdate(java.util.List.of(1L), "feature");
        assertTrue(article.getIsFeatured());

        service.batchUpdate(java.util.List.of(1L), "private");
        assertEquals("private", article.getStatus());
    }

    @Test
    void latestPublishedClampsInvalidLimit() {
        when(articleMapper.selectList(any())).thenReturn(java.util.List.of());
        service.getLatestPublished(-5);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaQueryWrapper<Article>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(articleMapper).selectList(captor.capture());
        assertTrue(captor.getValue().getSqlSegment().contains("LIMIT 1"));
    }

    @Test
    void normalizeTagIdsFiltersNullsAndDuplicates() {
        assertEquals(java.util.List.of(2L, 5L),
                ArticleService.normalizeTagIds(java.util.Arrays.asList(null, 2L, 5L, 2L, null)));
        assertEquals(java.util.List.of(), ArticleService.normalizeTagIds(null));
    }

    @Test
    void createInsertsEachDistinctTagOnce() {
        ArticleRequest req = request("标签文章", "# 正文");
        req.setTagIds(java.util.Arrays.asList(3L, 3L, null, 4L));
        when(articleContentRepository.findByArticleId(anyLong())).thenReturn(Optional.empty());
        doAnswer(invocation -> {
            ((Article) invocation.getArgument(0)).setId(11L);
            return 1;
        }).when(articleMapper).insert(any(Article.class));

        service.create(req);

        verify(articleTagMapper, org.mockito.Mockito.times(2)).insert(any(com.blog.entity.ArticleTag.class));
    }

    @Test
    void updateRejectsArticleInRecycleBin() {
        Article deleted = article(1L);
        deleted.setDeletedAt(java.time.LocalDateTime.now());
        when(articleMapper.selectById(1L)).thenReturn(deleted);

        assertThrows(IllegalArgumentException.class, () -> service.update(1L, request("新标题", "# 正文")));
        verify(articleMapper, never()).updateById(any(Article.class));
    }

    @Test
    void statusWhitelistRejectsInvalidArticleStatus() {
        assertEquals("published", ArticleService.validateStatus("published"));
        assertThrows(IllegalArgumentException.class, () -> ArticleService.validateStatus(null));
        assertThrows(IllegalArgumentException.class, () -> ArticleService.validateStatus("deleted"));
        assertThrows(IllegalArgumentException.class, () -> service.getAllArticles(1, 10, "bogus", null, null, null, null));
    }

    @Test
    void permanentlyDeleteRejectsMissingArticle() {
        when(articleMapper.selectById(99L)).thenReturn(null);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.permanentlyDelete(99L));
        assertTrue(ex.getMessage().contains("文章不存在"));
        verify(articleMapper, never()).deleteById(anyLong());
    }

    @Test
    void restoreRevisionWritesBackMysqlContentMd() {
        Article article = article(1L);
        ArticleRevision rev = new ArticleRevision();
        rev.setId(10L);
        rev.setArticleId(1L);
        rev.setTitle("旧标题");
        rev.setContentMd("# 旧正文");
        when(articleMapper.selectById(1L)).thenReturn(article);
        when(articleRevisionMapper.selectById(10L)).thenReturn(rev);
        when(articleContentRepository.findByArticleId(1L)).thenReturn(Optional.empty());

        service.restoreRevision(1L, 10L);

        verify(articleMapper).updateContentMd(1L, "# 旧正文");
        assertEquals("旧标题", article.getTitle());
    }

    private static ArticleRequest request(String title, String contentMd) {
        ArticleRequest request = new ArticleRequest();
        request.setTitle(title);
        request.setSummary("摘要");
        request.setStatus("draft");
        request.setIsPublic(true);
        request.setContentMd(contentMd);
        return request;
    }

    private static Article article(Long id) {
        Article article = new Article();
        article.setId(id);
        article.setTitle("测试文章");
        article.setStatus("draft");
        article.setIsPublic(true);
        article.setViewCount(0);
        return article;
    }
}
