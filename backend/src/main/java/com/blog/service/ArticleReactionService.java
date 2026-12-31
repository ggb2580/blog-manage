package com.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.dto.ReactionStatusResponse;
import com.blog.entity.Article;
import com.blog.entity.ArticleReaction;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.ArticleReactionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ArticleReactionService {

    private static final String TYPE_LIKE = "like";
    private static final String TYPE_FAVORITE = "favorite";

    private final ArticleReactionMapper reactionMapper;
    private final ArticleMapper articleMapper;

    public ReactionStatusResponse getStatus(Long articleId, String visitorKey) {
        ReactionStatusResponse status = new ReactionStatusResponse();
        List<ArticleReaction> all = reactionMapper.selectList(
                new LambdaQueryWrapper<ArticleReaction>().eq(ArticleReaction::getArticleId, articleId));
        for (ArticleReaction r : all) {
            if (TYPE_LIKE.equals(r.getReactionType())) {
                status.setLikes(status.getLikes() + 1);
                if (Objects.equals(r.getVisitorKey(), visitorKey)) status.setLiked(true);
            } else if (TYPE_FAVORITE.equals(r.getReactionType())) {
                status.setFavorites(status.getFavorites() + 1);
                if (Objects.equals(r.getVisitorKey(), visitorKey)) status.setFavorited(true);
            }
        }
        return status;
    }

    @Transactional
    public ReactionStatusResponse toggle(Long articleId, String visitorKey, String type) {
        if (!TYPE_LIKE.equals(type) && !TYPE_FAVORITE.equals(type)) {
            throw new IllegalArgumentException("不支持的操作类型");
        }
        Article article = articleMapper.selectById(articleId);
        if (article == null || !"published".equals(article.getStatus())
                || !Boolean.TRUE.equals(article.getIsPublic()) || article.getDeletedAt() != null) {
            throw new IllegalArgumentException("文章不存在或未发布");
        }
        LambdaQueryWrapper<ArticleReaction> wrapper = new LambdaQueryWrapper<ArticleReaction>()
                .eq(ArticleReaction::getArticleId, articleId)
                .eq(ArticleReaction::getVisitorKey, visitorKey)
                .eq(ArticleReaction::getReactionType, type);
        if (reactionMapper.selectCount(wrapper) > 0) {
            reactionMapper.delete(wrapper);
        } else {
            ArticleReaction reaction = new ArticleReaction();
            reaction.setArticleId(articleId);
            reaction.setVisitorKey(visitorKey);
            reaction.setReactionType(type);
            reactionMapper.insert(reaction);
        }
        return getStatus(articleId, visitorKey);
    }
}
