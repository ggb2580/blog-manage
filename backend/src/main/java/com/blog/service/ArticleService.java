package com.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.dto.ArticleNeighborsResponse;
import com.blog.dto.ArticleRequest;
import com.blog.common.BatchIds;
import com.blog.common.PageParams;
import com.blog.dto.ArticleResponse;
import com.blog.entity.*;
import com.blog.mapper.*;
import com.blog.repository.ArticleContentRepository;
import com.blog.search.ArticleSearchDocument;
import com.blog.search.ArticleSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleService {

    private static final Set<String> VALID_STATUSES = Set.of("draft", "published", "private", "scheduled");

    private final ArticleMapper articleMapper;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;
    private final ArticleTagMapper articleTagMapper;
    private final ArticleRevisionMapper articleRevisionMapper;
    private final ArticleContentRepository articleContentRepository;
    private final ArticleSearchService searchService;
    private final ViewCountService viewCountService;

    public Page<ArticleResponse> getPublicArticles(int page, int size, Long categoryId, Long tagId) {
        page = PageParams.page(page);
        size = PageParams.size(size);
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, "published")
                .eq(Article::getIsPublic, true)
                .isNull(Article::getDeletedAt)
                .eq(categoryId != null, Article::getCategoryId, categoryId)
                .orderByDesc(Article::getIsPinned)
                .orderByDesc(Article::getCreatedAt);

        // 标签过滤必须在分页之前完成，否则 total 统计的是全部文章、且当前页记录会被过滤掉导致数量不足
        if (tagId != null) {
            List<Long> taggedArticleIds = articleTagMapper.selectList(
                    new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getTagId, tagId)
            ).stream().map(ArticleTag::getArticleId).collect(Collectors.toList());
            if (taggedArticleIds.isEmpty()) {
                return new Page<>(page, size, 0);
            }
            wrapper.in(Article::getId, taggedArticleIds);
        }

        Page<Article> articlePage = articleMapper.selectPage(new Page<>(page, size), wrapper);

        Page<ArticleResponse> responsePage = new Page<>(articlePage.getCurrent(), articlePage.getSize(), articlePage.getTotal());
        // 列表页只需要元数据，不加载正文，避免每篇文章触发一次 MongoDB/MySQL 正文查询
        responsePage.setRecords(articlePage.getRecords().stream()
                .map(a -> toResponse(a, false))
                .collect(Collectors.toList()));
        return responsePage;
    }

    public Page<ArticleResponse> getAllArticles(int page, int size, String status) {
        return getAllArticles(page, size, status, null, null, null, null);
    }

    public Page<ArticleResponse> getAllArticles(int page, int size, String status, String keyword,
                                                Long categoryId, String sort, String order) {
        page = PageParams.page(page);
        size = PageParams.size(size);
        String kw = keyword == null ? null : keyword.trim();
        String safeStatus = status == null || status.isEmpty() ? null : validateStatus(status);
        boolean asc = "asc".equalsIgnoreCase(order);
        LambdaQueryWrapper<Article> query = new LambdaQueryWrapper<Article>()
                .isNull(Article::getDeletedAt)
                .eq(safeStatus != null, Article::getStatus, safeStatus)
                .eq(categoryId != null, Article::getCategoryId, categoryId)
                .and(kw != null && !kw.isEmpty(), w -> w.like(Article::getTitle, kw)
                        .or().like(Article::getSummary, kw)
                        .or().like(Article::getSlug, kw));
        // 排序字段白名单，避免任意列名注入
        switch (sort == null ? "" : sort) {
            case "viewCount" -> query.orderBy(true, asc, Article::getViewCount);
            case "updatedAt" -> query.orderBy(true, asc, Article::getUpdatedAt);
            case "createdAt" -> query.orderBy(true, asc, Article::getCreatedAt);
            default -> query.orderByDesc(Article::getCreatedAt);
        }
        Page<Article> articlePage = articleMapper.selectPage(new Page<>(page, size), query);

        Page<ArticleResponse> responsePage = new Page<>(articlePage.getCurrent(), articlePage.getSize(), articlePage.getTotal());
        responsePage.setRecords(articlePage.getRecords().stream()
                .map(a -> toResponse(a, false))
                .collect(Collectors.toList()));
        return responsePage;
    }

    public ArticleResponse getById(Long id) {
        Article article = articleMapper.selectOne(
                new LambdaQueryWrapper<Article>().eq(Article::getId, id).isNull(Article::getDeletedAt));
        if (article == null) return null;
        return toResponse(article);
    }

    public ArticleResponse getPublicById(Long id) {
        Article article = articleMapper.selectOne(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getId, id)
                        .eq(Article::getStatus, "published")
                        .eq(Article::getIsPublic, true)
                        .isNull(Article::getDeletedAt)
        );
        if (article == null) return null;

        viewCountService.incrementViewCount(id);
        article.setViewCount(viewCountService.getViewCount(id));

        return toResponse(article);
    }

    public ArticleResponse getPublicBySlug(String slug) {
        Article article = articleMapper.selectOne(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getSlug, slug)
                        .eq(Article::getStatus, "published")
                        .eq(Article::getIsPublic, true)
                        .isNull(Article::getDeletedAt)
        );
        if (article == null) return null;

        viewCountService.incrementViewCount(article.getId());
        article.setViewCount(viewCountService.getViewCount(article.getId()));

        return toResponse(article);
    }

    public ArticleNeighborsResponse getNeighbors(Long id) {
        ArticleNeighborsResponse result = new ArticleNeighborsResponse();
        Article current = articleMapper.selectOne(
                new LambdaQueryWrapper<Article>()
                        .select(Article::getId, Article::getCreatedAt)
                        .eq(Article::getId, id)
                        .eq(Article::getStatus, "published")
                        .eq(Article::getIsPublic, true)
                        .isNull(Article::getDeletedAt)
        );
        if (current == null || current.getCreatedAt() == null) return result;
        Article prev = articleMapper.selectPrevious(id, current.getCreatedAt());
        Article next = articleMapper.selectNext(id, current.getCreatedAt());
        if (prev != null) result.setPrevious(new ArticleNeighborsResponse.ArticleNav(prev.getId(), prev.getTitle(), prev.getSlug()));
        if (next != null) result.setNext(new ArticleNeighborsResponse.ArticleNav(next.getId(), next.getTitle(), next.getSlug()));
        return result;
    }

    @Transactional
    public ArticleResponse create(ArticleRequest request) {
        Article article = new Article();
        article.setTitle(request.getTitle());
        article.setSummary(request.getSummary());
        article.setCoverImage(request.getCoverImage());
        article.setCategoryId(request.getCategoryId());
        article.setStatus(validateStatus(request.getStatus() == null ? "draft" : request.getStatus()));
        article.setIsPublic(request.getIsPublic() != null ? request.getIsPublic() : true);
        article.setPublishAt(request.getPublishAt());
        article.setIsPinned(Boolean.TRUE.equals(request.getIsPinned()));
        article.setIsFeatured(Boolean.TRUE.equals(request.getIsFeatured()));
        article.setViewCount(0);
        article.setContentMd(request.getContentMd());
        articleMapper.insert(article);
        article.setSlug(resolveSlug(request.getSlug(), article.getId()));
        articleMapper.updateById(article);

        // 正文双写：MySQL 冗余（必成功，随 article 插入）+ MongoDB 主存储（失败只告警不阻断）
        saveContentToMongo(article.getId(), request.getContentMd());
        saveRevision(article, request.getContentMd());

        // Save tags
        for (Long tagId : normalizeTagIds(request.getTagIds())) {
            ArticleTag articleTag = new ArticleTag();
            articleTag.setArticleId(article.getId());
            articleTag.setTagId(tagId);
            articleTagMapper.insert(articleTag);
        }

        // Sync to ElasticSearch
        syncToSearch(article);

        return toResponse(article);
    }

    @Transactional
    public ArticleResponse update(Long id, ArticleRequest request) {
        Article article = articleMapper.selectById(id);
        if (article == null) throw new IllegalArgumentException("文章不存在");
        if (article.getDeletedAt() != null) throw new IllegalArgumentException("文章在回收站中，请先恢复后再编辑");

        article.setTitle(request.getTitle());
        article.setSummary(request.getSummary());
        article.setCoverImage(request.getCoverImage());
        article.setCategoryId(request.getCategoryId());
        article.setStatus(validateStatus(request.getStatus()));
        article.setIsPublic(request.getIsPublic());
        article.setPublishAt(request.getPublishAt());
        article.setIsPinned(Boolean.TRUE.equals(request.getIsPinned()));
        article.setIsFeatured(Boolean.TRUE.equals(request.getIsFeatured()));
        article.setSlug(resolveSlug(request.getSlug(), id));
        articleMapper.updateById(article);

        // 正文双写：MySQL 冗余（必成功）+ MongoDB 主存储（失败只告警不阻断）
        articleMapper.updateContentMd(id, request.getContentMd());
        saveContentToMongo(id, request.getContentMd());
        saveRevision(article, request.getContentMd());

        // Update tags
        articleTagMapper.delete(new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, id));
        for (Long tagId : normalizeTagIds(request.getTagIds())) {
            ArticleTag articleTag = new ArticleTag();
            articleTag.setArticleId(id);
            articleTag.setTagId(tagId);
            articleTagMapper.insert(articleTag);
        }

        // Sync to ElasticSearch
        syncToSearch(article);

        return toResponse(article);
    }

    /** 软删除：移入回收站，前台和检索立即不可见，但可随时恢复 */
    @Transactional
    public void softDelete(Long id) {
        Article article = articleMapper.selectById(id);
        if (article == null || article.getDeletedAt() != null) return;
        article.setDeletedAt(LocalDateTime.now());
        articleMapper.updateById(article);
        searchService.delete(id);
    }

    @Transactional
    public void restore(Long id) {
        Article article = articleMapper.selectById(id);
        if (article == null || article.getDeletedAt() == null) return;
        article.setDeletedAt(null);
        articleMapper.updateById(article);
        syncToSearch(article);
    }

    /** 彻底删除（回收站清空时调用），同时清理正文与标签关联 */
    @Transactional
    public void permanentlyDelete(Long id) {
        if (articleMapper.selectById(id) == null) {
            throw new IllegalArgumentException("文章不存在：" + id);
        }
        articleMapper.deleteById(id);
        try {
            articleContentRepository.deleteByArticleId(id);
        } catch (Exception e) {
            log.warn("删除 MongoDB 正文失败（MySQL 记录已删除），articleId={}: {}", id, e.getMessage());
        }
        articleTagMapper.delete(new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, id));
        searchService.delete(id);
    }

    public Page<ArticleResponse> getRecycleBin(int page, int size) {
        return getRecycleBin(page, size, null);
    }

    public Page<ArticleResponse> getRecycleBin(int page, int size, String keyword) {
        page = PageParams.page(page);
        size = PageParams.size(size);
        String kw = keyword == null ? null : keyword.trim();
        if (kw != null && kw.isEmpty()) kw = null;
        Page<Article> articlePage = articleMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<Article>()
                        .isNotNull(Article::getDeletedAt)
                        .like(kw != null, Article::getTitle, kw)
                        .orderByDesc(Article::getDeletedAt)
        );
        Page<ArticleResponse> responsePage = new Page<>(articlePage.getCurrent(), articlePage.getSize(), articlePage.getTotal());
        responsePage.setRecords(articlePage.getRecords().stream()
                .map(a -> toResponse(a, false)).collect(Collectors.toList()));
        return responsePage;
    }

    /** 定时发布：每分钟检查一次到点的 scheduled 文章并转为 published */
    @Scheduled(fixedDelay = 60000)
    public void publishScheduledArticles() {
        List<Article> due = articleMapper.selectList(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, "scheduled")
                        .isNull(Article::getDeletedAt)
                        .le(Article::getPublishAt, LocalDateTime.now())
        );
        for (Article article : due) {
            article.setStatus("published");
            articleMapper.updateById(article);
            syncToSearch(article);
            log.info("定时发布文章: {} ({})", article.getTitle(), article.getId());
        }
    }

    /** 热门文章排行：结合数据库阅读量与 Redis 实时计数 */
    public List<ArticleResponse> getPopularArticles(int limit) {
        int safeLimit = Math.max(Math.min(limit, 50), 1);
        List<Article> candidates = articleMapper.selectList(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, "published")
                        .eq(Article::getIsPublic, true)
                        .isNull(Article::getDeletedAt)
                        .orderByDesc(Article::getViewCount)
                        .last("LIMIT " + Math.max(safeLimit * 3, 20))
        );
        return candidates.stream()
                .map(this::toSimpleResponse)
                .sorted(Comparator.comparingInt(ArticleResponse::getViewCount).reversed())
                .limit(safeLimit)
                .collect(Collectors.toList());
    }

    private void saveRevision(Article article, String contentMd) {
        try {
            ArticleRevision rev = new ArticleRevision();
            rev.setArticleId(article.getId());
            rev.setTitle(article.getTitle());
            rev.setSummary(article.getSummary());
            rev.setContentMd(contentMd);
            rev.setCategoryId(article.getCategoryId());
            rev.setStatus(article.getStatus());
            articleRevisionMapper.insert(rev);
            articleRevisionMapper.trimRevisions(article.getId());
        } catch (Exception e) {
            log.warn("保存文章修订失败，articleId={}: {}", article.getId(), e.getMessage());
        }
    }

    public List<ArticleRevision> getRevisions(Long articleId) {
        return articleRevisionMapper.selectList(
                new LambdaQueryWrapper<ArticleRevision>()
                        .eq(ArticleRevision::getArticleId, articleId)
                        .orderByDesc(ArticleRevision::getId)
        );
    }

    @Transactional
    public ArticleResponse restoreRevision(Long articleId, Long revisionId) {
        ArticleRevision rev = articleRevisionMapper.selectById(revisionId);
        Article article = articleMapper.selectById(articleId);
        if (rev == null || article == null || !articleId.equals(rev.getArticleId())) {
            throw new IllegalArgumentException("修订记录或文章不存在");
        }
        article.setTitle(rev.getTitle());
        article.setSummary(rev.getSummary());
        article.setCategoryId(rev.getCategoryId());
        article.setStatus(rev.getStatus());
        article.setContentMd(rev.getContentMd());
        articleMapper.updateById(article);
        // Article.contentMd 标注 select=false 且不参与常规 updateById，必须显式写回 MySQL 冗余副本，
        // 否则 MongoDB 不可用或缺失文档时回滚后正文仍是旧版本
        articleMapper.updateContentMd(articleId, rev.getContentMd());
        saveContentToMongo(articleId, rev.getContentMd());
        saveRevision(article, rev.getContentMd());
        syncToSearch(article);
        return toResponse(article);
    }

    @Transactional
    public boolean setPinned(Long id, boolean pinned) {
        Article article = articleMapper.selectById(id);
        if (article == null) return false;
        article.setIsPinned(pinned);
        articleMapper.updateById(article);
        return true;
    }

    public boolean setFeatured(Long id, boolean featured) {
        Article article = articleMapper.selectById(id);
        if (article == null) return false;
        article.setIsFeatured(featured);
        articleMapper.updateById(article);
        return true;
    }

    @Transactional
    public boolean setStatus(Long id, String status) {
        Article article = articleMapper.selectById(id);
        if (article == null) return false;
        article.setStatus(validateStatus(status));
        articleMapper.updateById(article);
        syncToSearch(article);
        return true;
    }

    /** 标签 ID 去重并过滤 null，避免重复关联或写入空 tag_id */
    static List<Long> normalizeTagIds(List<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) return List.of();
        return tagIds.stream().filter(Objects::nonNull)
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new)).stream().toList();
    }

    static String validateStatus(String status) {
        if (status == null || !VALID_STATUSES.contains(status)) {
            throw new IllegalArgumentException("无效的文章状态：" + status);
        }
        return status;
    }

    /** 批量操作整体事务：任一文章不存在或同步失败时全部回滚，避免部分生效 */
    @Transactional
    public void batchUpdate(List<Long> ids, String action) {
        List<Long> safeIds = BatchIds.normalize(ids, "文章");
        if (!List.of("delete", "pin", "unpin", "publish", "draft", "private", "feature", "unfeature").contains(action)) {
            throw new IllegalArgumentException("不支持的批量操作");
        }
        for (Long id : safeIds) {
            switch (action) {
                case "delete" -> softDelete(id);
                case "pin" -> requireExists(setPinned(id, true), id);
                case "unpin" -> requireExists(setPinned(id, false), id);
                case "publish" -> requireExists(setStatus(id, "published"), id);
                case "draft" -> requireExists(setStatus(id, "draft"), id);
                case "private" -> requireExists(setStatus(id, "private"), id);
                case "feature" -> requireExists(setFeatured(id, true), id);
                case "unfeature" -> requireExists(setFeatured(id, false), id);
                default -> throw new IllegalArgumentException("不支持的批量操作");
            }
        }
    }

    private void requireExists(boolean exists, Long id) {
        if (!exists) throw new IllegalArgumentException("文章不存在：" + id);
    }

    private String resolveSlug(String input, Long articleId) {
        String base = input == null ? "" : input.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (base.length() > 80) base = base.substring(0, 80).replaceAll("-+$", "");
        if (base.isEmpty()) base = "post-" + (articleId != null ? articleId : System.currentTimeMillis());

        String candidate = base;
        int suffix = 2;
        while (articleMapper.selectCount(new LambdaQueryWrapper<Article>()
                .eq(Article::getSlug, candidate)
                .ne(articleId != null, Article::getId, articleId)
                .isNull(Article::getDeletedAt)) > 0) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    /**
     * 正文写入 MongoDB 主存储。MongoDB 不可用时只告警，不阻断文章保存——
     * 正文已冗余写入 MySQL，读取端可从 MySQL 兜底恢复。
     */
    private void saveContentToMongo(Long articleId, String contentMd) {
        try {
            ArticleContent content = articleContentRepository.findByArticleId(articleId)
                    .orElse(new ArticleContent());
            content.setArticleId(articleId);
            content.setContentMd(contentMd);
            articleContentRepository.save(content);
        } catch (Exception e) {
            log.warn("正文写入 MongoDB 失败（已冗余至 MySQL，可正常读取），articleId={}: {}",
                    articleId, e.getMessage());
        }
    }

    /**
     * 读取正文：MongoDB 优先； MongoDB 无记录或不可用时，回退到 MySQL 冗余副本。
     */
    private String resolveContentMd(Long articleId) {
        try {
            Optional<ArticleContent> content = articleContentRepository.findByArticleId(articleId);
            if (content.isPresent() && content.get().getContentMd() != null) {
                return content.get().getContentMd();
            }
        } catch (Exception e) {
            log.warn("从 MongoDB 读取正文失败，回退 MySQL 冗余副本，articleId={}: {}",
                    articleId, e.getMessage());
        }
        return articleMapper.selectContentMdById(articleId);
    }

    private void syncToSearch(Article article) {
        if (!"published".equals(article.getStatus()) || !Boolean.TRUE.equals(article.getIsPublic())) {
            searchService.delete(article.getId());
            return;
        }

        ArticleSearchDocument doc = new ArticleSearchDocument();
        doc.setId(article.getId());
        doc.setTitle(article.getTitle());
        doc.setSummary(article.getSummary());
        doc.setViewCount(article.getViewCount());
        doc.setCreatedAt(article.getCreatedAt());

        if (article.getCategoryId() != null) {
            Category category = categoryMapper.selectById(article.getCategoryId());
            if (category != null) doc.setCategoryName(category.getName());
        }

        List<ArticleTag> articleTags = articleTagMapper.selectList(
                new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, article.getId()));
        List<Long> tagIds = articleTags.stream().map(ArticleTag::getTagId).collect(Collectors.toList());
        if (!tagIds.isEmpty()) {
            doc.setTags(tagMapper.selectBatchIds(tagIds).stream().map(Tag::getName).collect(Collectors.toList()));
        }

        doc.setContentMd(resolveContentMd(article.getId()));

        searchService.save(doc);
    }

    public List<ArticleResponse> getLatestPublished(int limit) {
        int safeLimit = Math.max(Math.min(limit, 50), 1);
        List<Article> list = articleMapper.selectList(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, "published")
                        .eq(Article::getIsPublic, true)
                        .isNull(Article::getDeletedAt)
                        .orderByDesc(Article::getCreatedAt)
                        .last("LIMIT " + safeLimit)
        );
        return list.stream().map(this::toSimpleResponse).collect(Collectors.toList());
    }

    /** 相关文章：同分类优先，不足时按共同标签补足，仍不足则取最新已发布文章 */
    public List<ArticleResponse> getRelatedArticles(Long articleId, int limit) {
        Article current = articleMapper.selectById(articleId);
        if (current == null) return List.of();
        int safeLimit = Math.max(Math.min(limit, 20), 1);
        List<Article> picked = new ArrayList<>();

        LambdaQueryWrapper<Article> base = new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, "published")
                .eq(Article::getIsPublic, true)
                .isNull(Article::getDeletedAt)
                .ne(Article::getId, articleId);

        if (current.getCategoryId() != null) {
            picked.addAll(articleMapper.selectList(new LambdaQueryWrapper<Article>()
                    .eq(Article::getStatus, "published")
                    .eq(Article::getIsPublic, true)
                    .isNull(Article::getDeletedAt)
                    .eq(Article::getCategoryId, current.getCategoryId())
                    .ne(Article::getId, articleId)
                    .orderByDesc(Article::getCreatedAt)
                    .last("LIMIT " + safeLimit)));
        }

        if (picked.size() < safeLimit) {
            List<Long> tagIds = articleTagMapper.selectList(
                    new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, articleId))
                    .stream().map(ArticleTag::getTagId).collect(Collectors.toList());
            if (!tagIds.isEmpty()) {
                Set<Long> taggedArticleIds = articleTagMapper.selectList(
                        new LambdaQueryWrapper<ArticleTag>().in(ArticleTag::getTagId, tagIds))
                        .stream().map(ArticleTag::getArticleId)
                        .filter(id -> !articleId.equals(id))
                        .collect(Collectors.toSet());
                if (!taggedArticleIds.isEmpty()) {
                    LambdaQueryWrapper<Article> taggedQuery = base.clone()
                            .in(Article::getId, taggedArticleIds)
                            .orderByDesc(Article::getCreatedAt)
                            .last("LIMIT " + (safeLimit - picked.size()));
                    excludePicked(taggedQuery, picked);
                    picked.addAll(articleMapper.selectList(taggedQuery));
                }
            }
        }

        if (picked.size() < safeLimit) {
            LambdaQueryWrapper<Article> latestQuery = base.clone()
                    .orderByDesc(Article::getCreatedAt)
                    .last("LIMIT " + (safeLimit - picked.size()));
            excludePicked(latestQuery, picked);
            picked.addAll(articleMapper.selectList(latestQuery));
        }

        return picked.stream().limit(safeLimit).map(this::toSimpleResponse).collect(Collectors.toList());
    }

    private void excludePicked(LambdaQueryWrapper<Article> query, List<Article> picked) {
        if (!picked.isEmpty()) {
            query.notIn(Article::getId, picked.stream().map(Article::getId).collect(Collectors.toList()));
        }
    }

    private ArticleResponse toSimpleResponse(Article article) {
        ArticleResponse resp = new ArticleResponse();
        resp.setId(article.getId());
        resp.setTitle(article.getTitle());
        resp.setSummary(article.getSummary());
        resp.setCoverImage(article.getCoverImage());
        resp.setSlug(article.getSlug());
        resp.setViewCount(viewCountService.getViewCount(article.getId()));
        resp.setCreatedAt(article.getCreatedAt());
        if (article.getCategoryId() != null) {
            Category category = categoryMapper.selectById(article.getCategoryId());
            if (category != null) resp.setCategoryName(category.getName());
        }
        return resp;
    }

    private ArticleResponse toResponse(Article article) {
        return toResponse(article, true);
    }

    private ArticleResponse toResponse(Article article, boolean includeContent) {
        ArticleResponse resp = new ArticleResponse();
        resp.setId(article.getId());
        resp.setTitle(article.getTitle());
        resp.setSummary(article.getSummary());
        resp.setCoverImage(article.getCoverImage());
        resp.setStatus(article.getStatus());
        resp.setIsPublic(article.getIsPublic());
        resp.setSlug(article.getSlug());
        resp.setPublishAt(article.getPublishAt());
        resp.setIsPinned(article.getIsPinned());
        resp.setIsFeatured(article.getIsFeatured());
        resp.setDeletedAt(article.getDeletedAt());

        int viewCount = viewCountService.getViewCount(article.getId());
        resp.setViewCount(viewCount);
        resp.setCategoryId(article.getCategoryId());
        resp.setCreatedAt(article.getCreatedAt());
        resp.setUpdatedAt(article.getUpdatedAt());

        if (article.getCategoryId() != null) {
            Category category = categoryMapper.selectById(article.getCategoryId());
            if (category != null) resp.setCategoryName(category.getName());
        }

        List<ArticleTag> articleTags = articleTagMapper.selectList(
                new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, article.getId()));
        List<Long> tagIds = articleTags.stream().map(ArticleTag::getTagId).collect(Collectors.toList());
        if (!tagIds.isEmpty()) {
            List<Tag> tags = tagMapper.selectBatchIds(tagIds);
            resp.setTags(tags.stream().map(Tag::getName).collect(Collectors.toList()));
            resp.setTagIds(tagIds);
        }

        // 正文读取：MongoDB 优先，缺失或不可用（连接异常）时回退 MySQL 冗余副本
        if (includeContent) {
            resp.setContentMd(resolveContentMd(article.getId()));
        }

        return resp;
    }
}
