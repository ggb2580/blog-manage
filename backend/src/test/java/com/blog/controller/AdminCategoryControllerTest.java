package com.blog.controller;

import com.blog.common.Result;
import com.blog.entity.Category;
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
        when(categoryMapper.selectById(5L)).thenReturn(new Category());
        when(articleMapper.selectCount(any())).thenReturn(3L);
        AdminCategoryController controller = new AdminCategoryController(categoryMapper, articleMapper);

        Result<Void> result = controller.delete(5L);

        assertEquals(400, result.getCode());
        verify(categoryMapper, never()).deleteById(anyLong());
    }

    @Test
    void createRejectsDuplicateNameAndTrimsInput() {
        Category existing = new Category();
        existing.setName("技术");
        when(categoryMapper.selectCount(any())).thenReturn(1L);
        AdminCategoryController controller = new AdminCategoryController(categoryMapper, articleMapper);

        Result<Category> dup = controller.create(existing);
        assertEquals(400, dup.getCode());
        verify(categoryMapper, never()).insert(any(Category.class));

        when(categoryMapper.selectCount(any())).thenReturn(0L);
        Category fresh = new Category();
        fresh.setName("  生活  ");
        Result<Category> ok = controller.create(fresh);
        assertEquals(200, ok.getCode());
        assertEquals("生活", fresh.getName());
        verify(categoryMapper).insert(fresh);
    }

    @Test
    void updateExcludesItselfFromDuplicateCheck() {
        when(categoryMapper.selectById(5L)).thenReturn(new Category());
        when(categoryMapper.selectCount(any())).thenReturn(0L);
        AdminCategoryController controller = new AdminCategoryController(categoryMapper, articleMapper);
        Category c = new Category();
        c.setName("技术");

        Result<Category> result = controller.update(5L, c);

        assertEquals(200, result.getCode());
        assertEquals(5L, c.getId());
        verify(categoryMapper).updateById(c);
    }

    @Test
    void deleteSucceedsWhenCategoryIsEmpty() {
        when(categoryMapper.selectById(5L)).thenReturn(new Category());
        when(articleMapper.selectCount(any())).thenReturn(0L);
        AdminCategoryController controller = new AdminCategoryController(categoryMapper, articleMapper);

        Result<Void> result = controller.delete(5L);

        assertEquals(200, result.getCode());
        verify(categoryMapper).deleteById(5L);
    }

    @Test
    void deleteReturns404WhenCategoryDoesNotExist() {
        when(categoryMapper.selectById(99L)).thenReturn(null);
        AdminCategoryController controller = new AdminCategoryController(categoryMapper, articleMapper);

        assertEquals(404, controller.delete(99L).getCode());
        verify(categoryMapper, never()).deleteById(anyLong());
        verifyNoInteractions(articleMapper);
    }

    @Test
    void updateReturns404WhenCategoryDoesNotExist() {
        when(categoryMapper.selectById(99L)).thenReturn(null);
        AdminCategoryController controller = new AdminCategoryController(categoryMapper, articleMapper);
        Category c = new Category();
        c.setName("不存在");

        Result<Category> result = controller.update(99L, c);

        assertEquals(404, result.getCode());
        verify(categoryMapper, never()).updateById(any(Category.class));
    }
}
