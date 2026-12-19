package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.common.Result;
import com.blog.dto.ArticleRequest;
import com.blog.entity.Category;
import com.blog.entity.Tag;
import com.blog.mapper.CategoryMapper;
import com.blog.mapper.TagMapper;
import com.blog.service.ArticleService;
import com.blog.utils.FrontMatterParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/admin/import")
@RequiredArgsConstructor
public class ArticleImportController {

    private final ArticleService articleService;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;

    @PostMapping("/markdown")
    public Result<ImportResult> importMarkdown(@RequestParam("file") MultipartFile file) {
        try {
            String content = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))
                    .lines().collect(Collectors.joining("\n"));

            FrontMatterParser.ParsedResult parsed = FrontMatterParser.parse(content);

            ArticleRequest req = new ArticleRequest();
            req.setTitle(parsed.getTitle() != null ? parsed.getTitle() : file.getOriginalFilename());
            req.setContentMd(parsed.getContent());
            req.setSummary(makeSummary(parsed.getContent()));
            req.setStatus("draft");
            req.setIsPublic(true);

            // Match category
            if (parsed.getCategory() != null) {
                Category cat = categoryMapper.selectOne(
                        new LambdaQueryWrapper<Category>()
                                .eq(Category::getName, parsed.getCategory())
                                .or()
                                .eq(Category::getSlug, parsed.getCategory())
                                .last("LIMIT 1")
                );
                if (cat != null) req.setCategoryId(cat.getId());
            }

            // Match tags
            if (!parsed.getTags().isEmpty()) {
                List<Long> tagIds = new ArrayList<>();
                for (String tagName : parsed.getTags()) {
                    Tag tag = tagMapper.selectOne(
                            new LambdaQueryWrapper<Tag>().eq(Tag::getName, tagName).last("LIMIT 1"));
                    if (tag != null) tagIds.add(tag.getId());
                }
                req.setTagIds(tagIds);
            }

            var response = articleService.create(req);

            ImportResult result = new ImportResult();
            result.setArticleId(response.getId());
            result.setTitle(response.getTitle());
            result.setTags(parsed.getTags());
            result.setCategory(parsed.getCategory());
            result.setSuccess(true);

            return Result.success(result);

        } catch (Exception e) {
            log.error("导入 Markdown 文件失败: {}", file.getOriginalFilename(), e);
            return Result.error("导入失败: " + e.getMessage());
        }
    }

    @PostMapping("/markdown/batch")
    public Result<List<ImportResult>> importBatch(@RequestParam("files") List<MultipartFile> files) {
        List<ImportResult> results = new ArrayList<>();
        for (MultipartFile file : files) {
            try {
                String content = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))
                        .lines().collect(Collectors.joining("\n"));

                FrontMatterParser.ParsedResult parsed = FrontMatterParser.parse(content);

                ArticleRequest req = new ArticleRequest();
                req.setTitle(parsed.getTitle() != null ? parsed.getTitle() : file.getOriginalFilename());
                req.setContentMd(parsed.getContent());
                req.setSummary(makeSummary(parsed.getContent()));
                req.setStatus("draft");
                req.setIsPublic(true);

                if (parsed.getCategory() != null) {
                    Category cat = categoryMapper.selectOne(
                            new LambdaQueryWrapper<Category>()
                                    .eq(Category::getName, parsed.getCategory())
                                    .or()
                                    .eq(Category::getSlug, parsed.getCategory())
                                    .last("LIMIT 1"));
                    if (cat != null) req.setCategoryId(cat.getId());
                }

                if (!parsed.getTags().isEmpty()) {
                    List<Long> tagIds = new ArrayList<>();
                    for (String tagName : parsed.getTags()) {
                        Tag tag = tagMapper.selectOne(
                                new LambdaQueryWrapper<Tag>().eq(Tag::getName, tagName).last("LIMIT 1"));
                        if (tag != null) tagIds.add(tag.getId());
                    }
                    req.setTagIds(tagIds);
                }

                var response = articleService.create(req);

                ImportResult r = new ImportResult();
                r.setArticleId(response.getId());
                r.setTitle(response.getTitle());
                r.setFileName(file.getOriginalFilename());
                r.setSuccess(true);
                results.add(r);
            } catch (Exception e) {
                ImportResult r = new ImportResult();
                r.setFileName(file.getOriginalFilename());
                r.setSuccess(false);
                r.setError(e.getMessage());
                results.add(r);
            }
        }
        return Result.success(results);
    }

    private String makeSummary(String content) {
        String plain = content.replaceAll("#+\\s*", "")
                .replaceAll("\\*\\*", "")
                .replaceAll("`", "")
                .replaceAll("!\\[.*?\\]\\(.*?\\)", "")
                .replaceAll("\\[.*?\\]\\(.*?\\)", "")
                .replaceAll("[-*] ", "")
                .trim();
        return plain.length() > 200 ? plain.substring(0, 200) + "..." : plain;
    }

    @lombok.Data
    public static class ImportResult {
        private Long articleId;
        private String title;
        private String fileName;
        private List<String> tags;
        private String category;
        private boolean success;
        private String error;
    }
}
