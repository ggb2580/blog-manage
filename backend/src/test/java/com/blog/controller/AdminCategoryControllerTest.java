package com.blog.controller;

import com.blog.common.Result;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.CategoryMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminCategoryControllerTest {

    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private ArticleMapper articleMapper;

    @Test
    void deleteRejectsWhenCategoryStillHasArticles() {
        when(articleMapper.selectCount(any())).thenReturn(3L);
        AdminCategoryController controller = new AdminCategoryController(categoryMapper, articleMapper);

        Result<Void> result = controller.delete(5L);

        assertEquals(400, result.getCode());
        verify(categoryMapper, never()).deleteById(anyLong());
    }

    @Test
    void deleteSucceedsWhenCategoryIsEmpty() {
        when(articleMapper.selectCount(any())).thenReturn(0L);
        AdminCategoryController controller = new AdminCategoryController(categoryMapper, articleMapper);

        Result<Void> result = controller.delete(5L);

        assertEquals(200, result.getCode());
        verify(categoryMapper).deleteById(5L);
    }
}
