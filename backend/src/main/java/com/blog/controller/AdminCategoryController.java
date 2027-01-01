package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.common.Result;
import com.blog.entity.Article;
import com.blog.entity.Category;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.CategoryMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/categories")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final CategoryMapper categoryMapper;
    private final ArticleMapper articleMapper;

    @GetMapping
    public Result<List<Category>> list() {
        return Result.success(categoryMapper.selectList(new LambdaQueryWrapper<Category>().orderByAsc(Category::getSortOrder)));
    }

    @PostMapping
    public Result<Category> create(@Valid @RequestBody Category category) {
        String name = category.getName() == null ? "" : category.getName().trim();
        if (name.isEmpty()) return Result.error(400, "分类名称不能为空");
        if (nameExists(name, null)) return Result.error(400, "分类名称已存在");
        category.setName(name);
        categoryMapper.insert(category);
        return Result.success(category);
    }

    @PutMapping("/{id}")
    public Result<Category> update(@PathVariable Long id, @Valid @RequestBody Category category) {
        if (categoryMapper.selectById(id) == null) return Result.error(404, "分类不存在");
        String name = category.getName() == null ? "" : category.getName().trim();
        if (name.isEmpty()) return Result.error(400, "分类名称不能为空");
        if (nameExists(name, id)) return Result.error(400, "分类名称已存在");
        category.setId(id);
        category.setName(name);
        categoryMapper.updateById(category);
        return Result.success(category);
    }

    private boolean nameExists(String name, Long excludeId) {
        LambdaQueryWrapper<Category> q = new LambdaQueryWrapper<Category>().eq(Category::getName, name);
        if (excludeId != null) q.ne(Category::getId, excludeId);
        Long count = categoryMapper.selectCount(q);
        return count != null && count > 0;
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (categoryMapper.selectById(id) == null) return Result.error(404, "分类不存在");
        Long count = articleMapper.selectCount(
                new LambdaQueryWrapper<Article>().eq(Article::getCategoryId, id));
        if (count != null && count > 0) {
            return Result.error(400, "该分类下还有 " + count + " 篇文章，请先移动到其他分类后再删除");
        }
        categoryMapper.deleteById(id);
        return Result.success();
    }
}
