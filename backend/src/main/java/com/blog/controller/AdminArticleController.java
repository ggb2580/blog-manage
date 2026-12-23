package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.Result;
import com.blog.dto.ArticleRequest;
import com.blog.dto.ArticleResponse;
import com.blog.entity.Article;
import com.blog.mapper.ArticleMapper;
import com.blog.service.ArticleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/articles")
@RequiredArgsConstructor
public class AdminArticleController {

    private final ArticleService articleService;
    private final ArticleMapper articleMapper;

    @GetMapping
    public Result<Page<ArticleResponse>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status) {
        return Result.success(articleService.getAllArticles(page, size, status));
    }

    @GetMapping("/{id}")
    public Result<ArticleResponse> detail(@PathVariable Long id) {
        ArticleResponse article = articleService.getById(id);
        if (article == null) {
            return Result.error(404, "文章不存在");
        }
        return Result.success(article);
    }

    @PostMapping
    public Result<ArticleResponse> create(@Valid @RequestBody ArticleRequest request) {
        return Result.success(articleService.create(request));
    }

    @PutMapping("/{id}")
    public Result<ArticleResponse> update(@PathVariable Long id, @Valid @RequestBody ArticleRequest request) {
        return Result.success(articleService.update(id, request));
    }

    /** 删除文章移入回收站，可在「回收站」恢复或彻底删除 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        articleService.softDelete(id);
        return Result.success();
    }

    @PutMapping("/{id}/pin")
    public Result<Void> pin(@PathVariable Long id, @RequestParam boolean isPinned) {
        Article article = articleMapper.selectById(id);
        if (article == null) return Result.error(404, "文章不存在");
        article.setIsPinned(isPinned);
        articleMapper.updateById(article);
        return Result.success();
    }

    @GetMapping("/recycle-bin")
    public Result<Page<ArticleResponse>> recycleBin(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(articleService.getRecycleBin(page, size));
    }

    @PutMapping("/recycle-bin/{id}/restore")
    public Result<Void> restore(@PathVariable Long id) {
        articleService.restore(id);
        return Result.success();
    }

    @DeleteMapping("/recycle-bin/{id}")
    public Result<Void> permanentlyDelete(@PathVariable Long id) {
        articleService.permanentlyDelete(id);
        return Result.success();
    }
}
