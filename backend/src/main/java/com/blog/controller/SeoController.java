package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.entity.Article;
import com.blog.mapper.ArticleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.format.DateTimeFormatter;
import java.util.List;

/** 搜索引擎基础文件：sitemap.xml 与 robots.txt */
@RestController
@RequiredArgsConstructor
public class SeoController {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final ArticleMapper articleMapper;

    @Value("${app.site-url:http://localhost:5173}")
    private String siteUrl;

    @GetMapping(value = "/sitemap.xml", produces = "application/xml; charset=UTF-8")
    public String sitemap() {
        String base = normalizeBaseUrl();
        List<Article> articles = articleMapper.selectList(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, "published")
                        .eq(Article::getIsPublic, true)
                        .isNull(Article::getDeletedAt)
                        .select(Article::getId, Article::getSlug, Article::getUpdatedAt)
                        .orderByDesc(Article::getUpdatedAt)
        );

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        // 静态栏目页同样需要被收录
        for (String path : List.of("/", "/blog", "/categories", "/tags", "/archives", "/about", "/guestbook", "/links")) {
            xml.append("  <url><loc>").append(escapeXml(base)).append(path)
                    .append("</loc><changefreq>weekly</changefreq><priority>")
                    .append(path.equals("/") ? "1.0" : "0.6")
                    .append("</priority></url>\n");
        }
        for (Article a : articles) {
            String path = a.getSlug() != null && !a.getSlug().isBlank()
                    ? "/posts/" + a.getSlug() : "/articles/" + a.getId();
            xml.append("  <url><loc>").append(escapeXml(base)).append(path).append("</loc>");
            if (a.getUpdatedAt() != null) {
                xml.append("<lastmod>").append(a.getUpdatedAt().format(DATE_FORMAT)).append("</lastmod>");
            }
            xml.append("<changefreq>monthly</changefreq><priority>0.8</priority></url>\n");
        }
        xml.append("</urlset>\n");
        return xml.toString();
    }

    @GetMapping(value = "/robots.txt", produces = "text/plain; charset=UTF-8")
    public String robots() {
        return "User-agent: *\n"
                + "Allow: /\n"
                + "Allow: /api/rss\n"
                + "Disallow: /api/admin/\n"
                + "Disallow: /api/auth/\n"
                + "\nSitemap: " + normalizeBaseUrl() + "/sitemap.xml\n";
    }

    private String normalizeBaseUrl() {
        String base = siteUrl == null ? "http://localhost:5173" : siteUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }

    private static String escapeXml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
