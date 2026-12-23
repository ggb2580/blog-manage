package com.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.dto.ArticleNeighborsResponse;
import com.blog.dto.ArticleRequest;
import com.blog.dto.ArticleResponse;
import com.blog.entity.*;
import com.blog.mapper.*;
import com.blog.repository.ArticleContentRepository;
import com.blog.search.ArticleSearchDocument;
import com.blog.search.ArticleSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleService {

    private final ArticleMapper articleMapper;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;
    private final ArticleTagMapper articleTagMapper;
    private final ArticleContentRepository articleContentRepository;
    private final ArticleSearchService searchService;
    private final ViewCountService viewCountService;

    public Page<ArticleResponse> getPublicArticles(int page, int size, Long categoryId, Long tagId) {
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, "published")
                .eq(Article::getIsPublic, true)
                .eq(categoryId != null, Article::getCategoryId, categoryId)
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
        responsePage.setRecords(articlePage.getRecords().stream()
                .map(this::toResponse)
                .collect(Collectors.toList()));
        return responsePage;
    }

    public Page<ArticleResponse> getAllArticles(int page, int size, String status) {
        Page<Article> articlePage = articleMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<Article>()
                        .eq(status != null && !status.isEmpty(), Article::getStatus, status)
                        .orderByDesc(Article::getCreatedAt)
        );

        Page<ArticleResponse> responsePage = new Page<>(articlePage.getCurrent(), articlePage.getSize(), articlePage.getTotal());
        responsePage.setRecords(articlePage.getRecords().stream()
                .map(this::toResponse)
                .collect(Collectors.toList()));
        return responsePage;
    }

    public ArticleResponse getById(Long id) {
        Article article = articleMapper.selectById(id);
        if (article == null) return null;
        return toResponse(article);
    }

    public ArticleResponse getPublicById(Long id) {
        Article article = articleMapper.selectOne(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getId, id)
                        .eq(Article::getStatus, "published")
                        .eq(Article::getIsPublic, true)
        );
        if (article == null) return null;

        viewCountService.incrementViewCount(id);
        article.setViewCount(viewCountService.getViewCount(id));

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
        );
        if (current == null || current.getCreatedAt() == null) return result;
        Article prev = articleMapper.selectPrevious(id, current.getCreatedAt());
        Article next = articleMapper.selectNext(id, current.getCreatedAt());
        if (prev != null) result.setPrevious(new ArticleNeighborsResponse.ArticleNav(prev.getId(), prev.getTitle()));
        if (next != null) result.setNext(new ArticleNeighborsResponse.ArticleNav(next.getId(), next.getTitle()));
        return result;
    }

    @Transactional
    public ArticleResponse create(ArticleRequest request) {
        Article article = new Article();
        article.setTitle(request.getTitle());
        article.setSummary(request.getSummary());
        article.setCoverImage(request.getCoverImage());
        article.setCategoryId(request.getCategoryId());
        article.setStatus(request.getStatus() != null ? request.getStatus() : "draft");
        article.setIsPublic(request.getIsPublic() != null ? request.getIsPublic() : true);
        article.setViewCount(0);
        article.setContentMd(request.getContentMd());
        articleMapper.insert(article);

        // 正文双写：MySQL 冗余（必成功，随 article 插入）+ MongoDB 主存储（失败只告警不阻断）
        saveContentToMongo(article.getId(), request.getContentMd());

        // Save tags
        if (request.getTagIds() != null) {
            for (Long tagId : request.getTagIds()) {
                ArticleTag articleTag = new ArticleTag();
                articleTag.setArticleId(article.getId());
                articleTag.setTagId(tagId);
                articleTagMapper.insert(articleTag);
            }
        }

        // Sync to ElasticSearch
        syncToSearch(article);

        return toResponse(article);
    }

    @Transactional
    public ArticleResponse update(Long id, ArticleRequest request) {
        Article article = articleMapper.selectById(id);
        if (article == null) throw new IllegalArgumentException("文章不存在");

        article.setTitle(request.getTitle());
        article.setSummary(request.getSummary());
        article.setCoverImage(request.getCoverImage());
        article.setCategoryId(request.getCategoryId());
        article.setStatus(request.getStatus());
        article.setIsPublic(request.getIsPublic());
        articleMapper.updateById(article);

        // 正文双写：MySQL 冗余（必成功）+ MongoDB 主存储（失败只告警不阻断）
        articleMapper.updateContentMd(id, request.getContentMd());
        saveContentToMongo(id, request.getContentMd());

        // Update tags
        articleTagMapper.delete(new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, id));
        if (request.getTagIds() != null) {
            for (Long tagId : request.getTagIds()) {
                ArticleTag articleTag = new ArticleTag();
                articleTag.setArticleId(id);
                articleTag.setTagId(tagId);
                articleTagMapper.insert(articleTag);
            }
        }

        // Sync to ElasticSearch
        syncToSearch(article);

        return toResponse(article);
    }

    @Transactional
    public void delete(Long id) {
        articleMapper.deleteById(id);
        try {
            articleContentRepository.deleteByArticleId(id);
        } catch (Exception e) {
            log.warn("删除 MongoDB 正文失败（MySQL 记录已删除），articleId={}: {}", id, e.getMessage());
        }
        articleTagMapper.delete(new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, id));
        searchService.delete(id);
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
        List<Article> list = articleMapper.selectList(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, "published")
                        .eq(Article::getIsPublic, true)
                        .orderByDesc(Article::getCreatedAt)
                        .last("LIMIT " + limit)
        );
        return list.stream().map(this::toSimpleResponse).collect(Collectors.toList());
    }

    public List<ArticleResponse> getRelatedArticles(Long articleId, int limit) {
        Article current = articleMapper.selectById(articleId);
        if (current == null || current.getCategoryId() == null) return List.of();

        List<Article> list = articleMapper.selectList(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, "published")
                        .eq(Article::getIsPublic, true)
                        .eq(Article::getCategoryId, current.getCategoryId())
                        .ne(Article::getId, articleId)
                        .orderByDesc(Article::getCreatedAt)
                        .last("LIMIT " + limit)
        );
        return list.stream().map(this::toSimpleResponse).collect(Collectors.toList());
    }

    private ArticleResponse toSimpleResponse(Article article) {
        ArticleResponse resp = new ArticleResponse();
        resp.setId(article.getId());
        resp.setTitle(article.getTitle());
        resp.setSummary(article.getSummary());
        resp.setCoverImage(article.getCoverImage());
        resp.setViewCount(viewCountService.getViewCount(article.getId()));
        resp.setCreatedAt(article.getCreatedAt());
        if (article.getCategoryId() != null) {
            Category category = categoryMapper.selectById(article.getCategoryId());
            if (category != null) resp.setCategoryName(category.getName());
        }
        return resp;
    }

    private ArticleResponse toResponse(Article article) {
        ArticleResponse resp = new ArticleResponse();
        resp.setId(article.getId());
        resp.setTitle(article.getTitle());
        resp.setSummary(article.getSummary());
        resp.setCoverImage(article.getCoverImage());
        resp.setStatus(article.getStatus());
        resp.setIsPublic(article.getIsPublic());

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
        }

        // 正文读取：MongoDB 优先，缺失或不可用（连接异常）时回退 MySQL 冗余副本
        String contentMd = resolveContentMd(article.getId());
        resp.setContentMd(contentMd);

        return resp;
    }
}
