package com.blog.controller;

import com.blog.common.Result;
import com.blog.dto.CommentCreateRequest;
import com.blog.dto.CommentResponse;
import com.blog.service.CommentService;
import com.blog.utils.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping("/api/articles/{articleId}/comments")
    public Result<List<CommentResponse>> list(@PathVariable Long articleId) {
        return Result.success(commentService.getApprovedComments(articleId));
    }

    @PostMapping("/api/articles/{articleId}/comments")
    public Result<CommentResponse> create(@PathVariable Long articleId,
                                          @Valid @RequestBody CommentCreateRequest request,
                                          HttpServletRequest servletRequest) {
        String ip = IpUtils.getClientIp(servletRequest);
        return Result.success(commentService.create(request, articleId, ip));
    }
}
