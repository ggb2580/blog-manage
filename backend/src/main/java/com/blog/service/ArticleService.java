package com.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.dto.ArticleRequest;
import com.blog.dto.ArticleResponse;
import com.blog.entity.*;
import com.blog.mapper.*;
import com.blog.repository.ArticleContentRepository;
import com.blog.search.ArticleSearchDocument;
import com.blog.search.ArticleSearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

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

        Page<Article> articlePage = articleMapper.selectPage(new Page<>(page, size), wrapper);

        if (tagId != null && articlePage.getRecords().size() > 0) {
            List<Long> articleIds = articlePage.getRecords().stream().map(Article::getId).collect(Collectors.toList());
            List<Long> matchedIds = articleTagMapper.selectList(
                    new LambdaQueryWrapper<ArticleTag>().in(ArticleTag::getArticleId, articleIds).eq(ArticleTag::getTagId, tagId)
            ).stream().map(ArticleTag::getArticleId).collect(Collectors.toList());
            List<Article> filtered = articlePage.getRecords().stream().filter(a -> matchedIds.contains(a.getId())).collect(Collectors.toList());
            articlePage.setRecords(filtered);
        }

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
        articleMapper.insert(article);

        // Save content to MongoDB
        ArticleContent content = new ArticleContent();
        content.setArticleId(article.getId());
        content.setContentMd(request.getContentMd());
        articleContentRepository.save(content);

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

        // Update content in MongoDB
        ArticleContent content = articleContentRepository.findByArticleId(id)
                .orElse(new ArticleContent());
        content.setArticleId(id);
        content.setContentMd(request.getContentMd());
        articleContentRepository.save(content);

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
        articleContentRepository.deleteByArticleId(id);
        articleTagMapper.delete(new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, id));
        searchService.delete(id);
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

        articleContentRepository.findByArticleId(article.getId()).ifPresent(content -> {
            doc.setContentMd(content.getContentMd());
        });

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

        articleContentRepository.findByArticleId(article.getId()).ifPresent(content -> {
            resp.setContentMd(content.getContentMd());
            resp.setContentHtml(content.getContentHtml());
        });

        return resp;
    }
}
