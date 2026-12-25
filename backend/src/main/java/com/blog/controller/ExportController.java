package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.blog.common.Result;
import com.blog.entity.Article;
import com.blog.entity.ArticleContent;
import com.blog.entity.ArticleTag;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.ArticleTagMapper;
import com.blog.mapper.CategoryMapper;
import com.blog.mapper.TagMapper;
import com.blog.repository.ArticleContentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RestController
@RequestMapping("/api/admin/export")
@RequiredArgsConstructor
public class ExportController {

    private final ArticleMapper articleMapper;
    private final CategoryMapper categoryMapper;
    private final ArticleTagMapper articleTagMapper;
    private final TagMapper tagMapper;
    private final ArticleContentRepository articleContentRepository;

    @GetMapping("/markdown")
    public ResponseEntity<byte[]> exportMarkdown() {
        // 回收站中的文章不应被导出
        List<Article> articles = articleMapper.selectList(
                new LambdaQueryWrapper<Article>().isNull(Article::getDeletedAt));
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (Article a : articles) {
                String catName = "未分类";
                if (a.getCategoryId() != null) {
                    var cat = categoryMapper.selectById(a.getCategoryId());
                    if (cat != null) catName = cat.getName();
                }

                List<ArticleTag> articleTags = articleTagMapper.selectList(
                        new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, a.getId()));
                List<String> tagNames = articleTags.stream()
                        .map(at -> tagMapper.selectById(at.getTagId()))
                        .filter(t -> t != null)
                        .map(t -> t.getName())
                        .collect(Collectors.toList());

                ArticleContent content = articleContentRepository.findByArticleId(a.getId()).orElse(null);
                // MongoDB 无正文时回退 MySQL 冗余副本，避免导出空文件
                String md = content != null && content.getContentMd() != null
                        ? content.getContentMd()
                        : articleMapper.selectContentMdById(a.getId());
                if (md == null) md = "";

                StringBuilder sb = new StringBuilder();
                sb.append("---\n");
                sb.append("title: \"").append(escapeYaml(a.getTitle())).append("\"\n");
                sb.append("date: ").append(a.getCreatedAt() != null ? a.getCreatedAt().toString() : "").append("\n");
                sb.append("category: ").append(catName).append("\n");
                sb.append("tags: [").append(String.join(", ", tagNames)).append("]\n");
                sb.append("status: ").append(a.getStatus()).append("\n");
                sb.append("---\n\n");
                sb.append(md);

                // 加 id 前缀避免同名文章在 zip 中重名导致 ZipException
                String safeTitle = (a.getTitle() == null ? "untitled" : a.getTitle())
                        .replaceAll("[\\\\/:*?\"<>|]", "_");
                String datePrefix = a.getCreatedAt() != null ? a.getCreatedAt().toLocalDate().toString() + "-" : "";
                String filename = a.getId() + "-" + datePrefix + safeTitle + ".md";

                zos.putNextEntry(new ZipEntry(filename));
                zos.write(sb.toString().getBytes("UTF-8"));
                zos.closeEntry();
            }

            // Metadata JSON
            zos.putNextEntry(new ZipEntry("export-info.txt"));
            String info = "导出时间: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "\n"
                    + "文章数量: " + articles.size() + "\n";
            zos.write(info.getBytes("UTF-8"));
            zos.closeEntry();

        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }

        String filename = "blog-export-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".zip";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(baos.toByteArray());
    }

    private String escapeYaml(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
