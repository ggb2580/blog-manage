package com.blog.controller;

import com.blog.common.Result;
import com.blog.entity.Tag;
import com.blog.mapper.ArticleTagMapper;
import com.blog.mapper.TagMapper;
import com.blog.mapper.TagMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminTagControllerTest {

    @Mock
    private TagMapper tagMapper;
    @Mock
    private ArticleTagMapper articleTagMapper;

    @Test
    void createRejectsDuplicateName() {
        when(tagMapper.selectCount(any())).thenReturn(2L);
        AdminTagController controller = new AdminTagController(tagMapper, articleTagMapper);
        Tag tag = new Tag();
        tag.setName(" Java ");

        Result<Tag> result = controller.create(tag);

        assertEquals(400, result.getCode());
        verify(tagMapper, never()).insert(any(Tag.class));
    }

    @Test
    void deleteRemovesArticleTagRelationsBeforeTag() {
        when(tagMapper.selectById(7L)).thenReturn(new Tag());
        AdminTagController controller = new AdminTagController(tagMapper, articleTagMapper);

        controller.delete(7L);

        InOrder order = inOrder(articleTagMapper, tagMapper);
        order.verify(articleTagMapper).delete(any());
        order.verify(tagMapper).deleteById(7L);
    }

    @Test
    void deleteReturns404WhenTagDoesNotExist() {
        when(tagMapper.selectById(99L)).thenReturn(null);
        AdminTagController controller = new AdminTagController(tagMapper, articleTagMapper);

        assertEquals(404, controller.delete(99L).getCode());
        verifyNoInteractions(articleTagMapper);
        verify(tagMapper, never()).deleteById(any(Tag.class));
    }


    @Test
    void updateReturns404WhenTagDoesNotExist() {
        when(tagMapper.selectById(99L)).thenReturn(null);
        AdminTagController controller = new AdminTagController(tagMapper, articleTagMapper);
        Tag tag = new Tag();
        tag.setName("不存在");

        Result<Tag> result = controller.update(99L, tag);

        assertEquals(404, result.getCode());
        verify(tagMapper, never()).updateById(any(Tag.class));
    }
}
