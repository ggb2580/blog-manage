package com.blog.controller;

import com.blog.common.PageParams;
import com.blog.common.Result;
import com.blog.search.ArticleSearchDocument;
import com.blog.search.ArticleSearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final ArticleSearchService searchService;

    @GetMapping
    public Result<List<ArticleSearchDocument>> search(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        if (keyword.isBlank()) {
            return Result.error("关键词不能为空");
        }
        return Result.success(searchService.search(keyword, PageParams.page(page), PageParams.size(size)));
    }

    @GetMapping("/suggest")
    public Result<List<String>> suggest(@RequestParam String keyword) {
        return Result.success(searchService.suggest(keyword));
    }
}
