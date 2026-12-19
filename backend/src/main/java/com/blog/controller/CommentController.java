package com.blog.controller;

import com.blog.common.Result;
import com.blog.entity.Comment;
import com.blog.service.CommentService;
import com.blog.service.VisitLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping("/api/articles/{articleId}/comments")
    public Result<List<Comment>> list(@PathVariable Long articleId) {
        return Result.success(commentService.getApprovedComments(articleId));
    }

    @PostMapping("/api/articles/{articleId}/comments")
    public Result<Comment> create(@PathVariable Long articleId,
                                   @RequestBody Comment comment,
                                   HttpServletRequest request) {
        comment.setArticleId(articleId);
        comment.setId(null);
        String ip = request.getRemoteAddr();
        Comment created = commentService.create(comment, ip);
        return Result.success(created);
    }
}
