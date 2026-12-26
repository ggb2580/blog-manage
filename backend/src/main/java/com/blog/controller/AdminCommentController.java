package com.blog.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.Result;
import com.blog.dto.BatchCommentRequest;
import com.blog.entity.Comment;
import com.blog.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/comments")
@RequiredArgsConstructor
public class AdminCommentController {

    private final CommentService commentService;

    @GetMapping
    public Result<Page<Comment>> list(@RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "20") int size,
                                       @RequestParam(required = false) String status,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) Long articleId) {
        return Result.success(commentService.getAllComments(page, size, status, keyword, articleId));
    }

    @PutMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id) {
        commentService.approve(id);
        return Result.success();
    }

    @PutMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id) {
        commentService.reject(id);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        commentService.delete(id);
        return Result.success();
    }

    @PostMapping("/{id}/reply")
    public Result<Comment> reply(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return Result.success(commentService.adminReply(id, body == null ? null : body.get("content")));
    }

    @PostMapping("/batch")
    public Result<Void> batch(@RequestBody BatchCommentRequest request) {
        commentService.batchUpdate(request.getIds(), request.getAction());
        return Result.success();
    }
}
