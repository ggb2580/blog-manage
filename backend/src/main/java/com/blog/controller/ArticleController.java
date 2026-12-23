package com.blog.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.Result;
import com.blog.dto.ArticleNeighborsResponse;
import com.blog.dto.ArticleResponse;
import com.blog.service.ArticleService;
import com.blog.service.VisitLogService;
import com.blog.utils.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/articles")
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleService articleService;
    private final VisitLogService visitLogService;

    @GetMapping
    public Result<Page<ArticleResponse>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long tagId) {
        return Result.success(articleService.getPublicArticles(page, size, categoryId, tagId));
    }

    @GetMapping("/popular")
    public Result<List<ArticleResponse>> popular(@RequestParam(defaultValue = "6") int limit) {
        return Result.success(articleService.getPopularArticles(Math.min(Math.max(limit, 1), 20)));
    }

    /** 同时支持 /api/articles/{id} 与 /api/articles/{slug} 两种公开访问方式 */
    @GetMapping("/{idOrSlug}")
    public Result<ArticleResponse> detail(@PathVariable String idOrSlug,
                                           HttpServletRequest request) {
        ArticleResponse article = idOrSlug.matches("\\d+")
                ? articleService.getPublicById(Long.valueOf(idOrSlug))
                : articleService.getPublicBySlug(idOrSlug);
        if (article == null) {
            return Result.error(404, "文章不存在");
        }

        visitLogService.logVisit(
                article.getSlug() != null ? "/posts/" + article.getSlug() : "/articles/" + article.getId(),
                article.getId(),
                IpUtils.getClientIp(request),
                request.getHeader("User-Agent"),
                request.getHeader("Referer")
        );

        return Result.success(article);
    }

    @GetMapping("/{id}/related")
    public Result<List<ArticleResponse>> related(@PathVariable Long id) {
        return Result.success(articleService.getRelatedArticles(id, 5));
    }

    @GetMapping("/{id}/neighbors")
    public Result<ArticleNeighborsResponse> neighbors(@PathVariable Long id) {
        return Result.success(articleService.getNeighbors(id));
    }
}
