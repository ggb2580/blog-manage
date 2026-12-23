package com.blog.controller;

import com.blog.common.Result;
import com.blog.dto.ReactionStatusResponse;
import com.blog.service.ArticleReactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/articles/{articleId}/reactions")
@RequiredArgsConstructor
public class ArticleReactionController {

    private static final String VISITOR_HEADER = "X-Visitor-Id";

    private final ArticleReactionService reactionService;

    @GetMapping
    public Result<ReactionStatusResponse> status(@PathVariable Long articleId,
                                                 @RequestHeader(value = VISITOR_HEADER, required = false) String visitorKey) {
        validateVisitorKey(visitorKey);
        return Result.success(reactionService.getStatus(articleId, visitorKey));
    }

    @PostMapping("/{type}")
    public Result<ReactionStatusResponse> toggle(@PathVariable Long articleId,
                                                 @PathVariable String type,
                                                 @RequestHeader(value = VISITOR_HEADER, required = false) String visitorKey) {
        validateVisitorKey(visitorKey);
        return Result.success(reactionService.toggle(articleId, visitorKey, type));
    }

    private static void validateVisitorKey(String key) {
        if (key == null || !key.matches("^[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}$")) {
            throw new IllegalArgumentException("缺少有效的访客标识");
        }
    }
}
