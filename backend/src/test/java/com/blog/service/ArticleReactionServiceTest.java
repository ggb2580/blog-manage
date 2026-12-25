package com.blog.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.blog.dto.ReactionStatusResponse;
import com.blog.entity.Article;
import com.blog.entity.ArticleReaction;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.ArticleReactionMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ArticleReactionServiceTest {

    private static final String VISITOR = "11111111-2222-4333-8444-555555555555";

    @Mock
    private ArticleReactionMapper reactionMapper;
    @Mock
    private ArticleMapper articleMapper;

    private ArticleReactionService service;

    @BeforeEach
    void setUp() {
        service = new ArticleReactionService(reactionMapper, articleMapper);
    }

    private Article publishedArticle() {
        Article a = new Article();
        a.setId(1L);
        a.setStatus("published");
        a.setIsPublic(true);
        return a;
    }

    private ArticleReaction reaction(String visitor, String type) {
        ArticleReaction r = new ArticleReaction();
        r.setArticleId(1L);
        r.setVisitorKey(visitor);
        r.setReactionType(type);
        return r;
    }

    @Test
    void toggle_shouldAddLikeThenRemoveIt() {
        when(articleMapper.selectById(1L)).thenReturn(publishedArticle());
        when(reactionMapper.selectCount(any())).thenReturn(0L, 1L);
        when(reactionMapper.selectList(any())).thenReturn(
                List.of(reaction(VISITOR, "like")),
                List.of()
        );

        ReactionStatusResponse added = service.toggle(1L, VISITOR, "like");
        assertEquals(1, added.getLikes());
        assertTrue(added.isLiked());
        verify(reactionMapper).insert(any(ArticleReaction.class));

        ReactionStatusResponse removed = service.toggle(1L, VISITOR, "like");
        assertEquals(0, removed.getLikes());
        assertFalse(removed.isLiked());
        verify(reactionMapper).delete(any(Wrapper.class));
    }

    @Test
    void toggle_shouldRejectUnsupportedType() {
        assertThrows(IllegalArgumentException.class, () -> service.toggle(1L, VISITOR, "share"));
        verifyNoInteractions(articleMapper, reactionMapper);
    }

    @Test
    void toggle_shouldRejectUnpublishedArticle() {
        Article draft = publishedArticle();
        draft.setStatus("draft");
        when(articleMapper.selectById(1L)).thenReturn(draft);

        assertThrows(IllegalArgumentException.class, () -> service.toggle(1L, VISITOR, "favorite"));
        verifyNoInteractions(reactionMapper);
    }

    @Test
    void toggle_shouldRejectPrivateOrDeletedArticle() {
        Article privateArticle = publishedArticle();
        privateArticle.setIsPublic(false);
        when(articleMapper.selectById(1L)).thenReturn(privateArticle);
        assertThrows(IllegalArgumentException.class, () -> service.toggle(1L, VISITOR, "like"));

        Article deleted = publishedArticle();
        deleted.setDeletedAt(java.time.LocalDateTime.now());
        when(articleMapper.selectById(1L)).thenReturn(deleted);
        assertThrows(IllegalArgumentException.class, () -> service.toggle(1L, VISITOR, "favorite"));
        verifyNoInteractions(reactionMapper);
    }

    @Test
    void getStatus_shouldCountOnlyCurrentVisitorAsActive() {
        when(reactionMapper.selectList(any())).thenReturn(List.of(
                reaction(VISITOR, "like"),
                reaction("99999999-8888-4777-8666-555555555555", "like"),
                reaction(VISITOR, "favorite")
        ));
        ReactionStatusResponse status = service.getStatus(1L, VISITOR);
        assertEquals(2, status.getLikes());
        assertEquals(1, status.getFavorites());
        assertTrue(status.isLiked());
        assertTrue(status.isFavorited());
    }
}
