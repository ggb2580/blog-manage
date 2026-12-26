package com.blog.controller;

import com.blog.mapper.ArticleTagMapper;
import com.blog.mapper.TagMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminTagControllerTest {

    @Mock
    private TagMapper tagMapper;
    @Mock
    private ArticleTagMapper articleTagMapper;

    @Test
    void deleteRemovesArticleTagRelationsBeforeTag() {
        AdminTagController controller = new AdminTagController(tagMapper, articleTagMapper);

        controller.delete(7L);

        InOrder order = inOrder(articleTagMapper, tagMapper);
        order.verify(articleTagMapper).delete(any());
        order.verify(tagMapper).deleteById(7L);
    }
}
