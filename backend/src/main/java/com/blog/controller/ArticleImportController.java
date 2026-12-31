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

    private static final long MAX_MD_SIZE = 5L * 1024 * 1024;

    private final ArticleService articleService;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;

    @PostMapping("/markdown")
    public Result<ImportResult> importMarkdown(@RequestParam("file") MultipartFile file) {
        try {
            FrontMatterParser.ParsedResult parsed = parse(file);
            ArticleRequest req = buildRequest(parsed, file);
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

    private static final int MAX_BATCH_FILES = 50;

    @PostMapping("/markdown/batch")
    public Result<List<ImportResult>> importBatch(@RequestParam("files") List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            return Result.error(400, "请选择要导入的 Markdown 文件");
        }
        if (files.size() > MAX_BATCH_FILES) {
            return Result.error(400, "单次最多导入 " + MAX_BATCH_FILES + " 个 Markdown 文件");
        }
        List<ImportResult> results = new ArrayList<>();
        for (MultipartFile file : files) {
            try {
                FrontMatterParser.ParsedResult parsed = parse(file);
                ArticleRequest req = buildRequest(parsed, file);
                var response = articleService.create(req);

                ImportResult r = new ImportResult();
                r.setArticleId(response.getId());
                r.setTitle(response.getTitle());
                r.setFileName(file.getOriginalFilename());
                r.setTags(parsed.getTags());
                r.setCategory(parsed.getCategory());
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

    private FrontMatterParser.ParsedResult parse(MultipartFile file) throws Exception {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (!name.endsWith(".md") && !name.endsWith(".markdown")) {
            throw new IllegalArgumentException("仅支持 .md 或 .markdown 文件");
        }
        if (file.isEmpty()) {
            throw new IllegalArgumentException("文件不能为空");
        }
        if (file.getSize() > MAX_MD_SIZE) {
            throw new IllegalArgumentException("单个 Markdown 文件不能超过 5MB");
        }
        String content;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            content = reader.lines().collect(Collectors.joining("\n"));
        }
        return FrontMatterParser.parse(content);
    }

    private ArticleRequest buildRequest(FrontMatterParser.ParsedResult parsed, MultipartFile file) {
        ArticleRequest req = new ArticleRequest();
        String title = parsed.getTitle() != null && !parsed.getTitle().isBlank()
                ? parsed.getTitle() : file.getOriginalFilename();
        // articles.title 为 VARCHAR(200)，超长标题需截断后入库
        req.setTitle(title.length() > 200 ? title.substring(0, 200) : title);
        req.setContentMd(parsed.getContent());
        req.setSummary(makeSummary(parsed.getContent()));
        req.setStatus("draft");
        req.setIsPublic(true);

        if (parsed.getCategory() != null && !parsed.getCategory().isBlank()) {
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
        return req;
    }

    static String makeSummary(String content) {
        if (content == null) return "";
        String plain = content.replaceAll("#+\\s*", "")
                .replaceAll("\\*\\*", "")
                .replaceAll("`", "")
                .replaceAll("!\\[.*?\\]\\(.*?\\)", "")
                .replaceAll("\\[.*?\\]\\(.*?\\)", "")
                .replaceAll("[-*] ", "")
                .replaceAll("\\s+", " ")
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
