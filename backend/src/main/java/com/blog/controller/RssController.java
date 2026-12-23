package com.blog.controller;

import com.blog.dto.ArticleResponse;
import com.blog.service.ArticleService;
import com.blog.service.SiteSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class RssController {

    private final ArticleService articleService;
    private final SiteSettingService siteSettingService;

    @Value("${app.site-url:http://localhost:5173}")
    private String siteUrl;

    @GetMapping(value = "/api/rss", produces = "application/rss+xml; charset=utf-8")
    public String rss() {
        String siteTitle = siteSettingService.getSetting("site_title");
        String siteDesc = siteSettingService.getSetting("site_description");
        if (siteTitle == null || siteTitle.isBlank()) siteTitle = "个人博客";
        if (siteDesc == null || siteDesc.isBlank()) siteDesc = "分享技术与生活";

        List<ArticleResponse> articles = articleService.getLatestPublished(20);

        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<rss version=\"2.0\" xmlns:atom=\"http://www.w3.org/2005/Atom\">\n");
        sb.append("  <channel>\n");
        sb.append("    <title>").append(escapeXml(siteTitle)).append("</title>\n");
        String base = siteUrl.endsWith("/") ? siteUrl.substring(0, siteUrl.length() - 1) : siteUrl;
        sb.append("    <link>").append(escapeXml(base)).append("</link>\n");
        sb.append("    <description>").append(escapeXml(siteDesc)).append("</description>\n");
        sb.append("    <language>zh-CN</language>\n");
        sb.append("    <atom:link href=\"").append(escapeXml(base)).append("/api/rss\" rel=\"self\" type=\"application/rss+xml\"/>\n");

        for (ArticleResponse a : articles) {
            String articleUrl = base + (a.getSlug() != null && !a.getSlug().isBlank()
                    ? "/posts/" + a.getSlug() : "/articles/" + a.getId());
            sb.append("    <item>\n");
            sb.append("      <title>").append(escapeXml(a.getTitle())).append("</title>\n");
            sb.append("      <link>").append(escapeXml(articleUrl)).append("</link>\n");
            sb.append("      <guid isPermaLink=\"true\">").append(escapeXml(articleUrl)).append("</guid>\n");
            if (a.getSummary() != null && !a.getSummary().isBlank()) {
                sb.append("      <description>").append(escapeXml(a.getSummary())).append("</description>\n");
            }
            if (a.getCreatedAt() != null) {
                sb.append("      <pubDate>").append(a.getCreatedAt().atZone(ZoneId.systemDefault()).format(DateTimeFormatter.RFC_1123_DATE_TIME)).append("</pubDate>\n");
            }
            sb.append("    </item>\n");
        }

        sb.append("  </channel>\n");
        sb.append("</rss>");
        return sb.toString();
    }

    private String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
