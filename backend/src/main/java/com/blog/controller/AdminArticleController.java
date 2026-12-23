package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.Result;
import com.blog.dto.ArticleRequest;
import com.blog.dto.ArticleResponse;
import com.blog.dto.BatchArticleRequest;
import com.blog.entity.Article;
import com.blog.entity.ArticleRevision;
import com.blog.mapper.ArticleMapper;
import com.blog.service.ArticleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
        articleService.setPinned(id, isPinned);
        return Result.success();
    }

    /** 文章批量操作：批量删除(移入回收站)、置顶/取消置顶、发布/转草稿 */
    @PostMapping("/batch")
    public Result<Void> batch(@RequestBody BatchArticleRequest request) {
        if (request.getIds() == null || request.getIds().isEmpty()) {
            return Result.error(400, "请先选择文章");
        }
        String action = request.getAction();
        if (!List.of("delete", "pin", "unpin", "publish", "draft").contains(action)) {
            return Result.error(400, "不支持的批量操作");
        }
        for (Long id : request.getIds()) {
            switch (action) {
                case "delete" -> articleService.softDelete(id);
                case "pin" -> articleService.setPinned(id, true);
                case "unpin" -> articleService.setPinned(id, false);
                case "publish" -> articleService.setStatus(id, "published");
                case "draft" -> articleService.setStatus(id, "draft");
            }
        }
        return Result.success();
    }

    @GetMapping("/{id}/revisions")
    public Result<List<ArticleRevision>> revisions(@PathVariable Long id) {
        return Result.success(articleService.getRevisions(id));
    }

    @PostMapping("/{id}/revisions/{revisionId}/restore")
    public Result<ArticleResponse> restoreRevision(@PathVariable Long id, @PathVariable Long revisionId) {
        return Result.success(articleService.restoreRevision(id, revisionId));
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
