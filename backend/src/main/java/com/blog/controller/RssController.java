package com.blog.controller;

import com.blog.dto.ArticleResponse;
import com.blog.service.ArticleService;
import com.blog.service.SiteSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class RssController {

    private final ArticleService articleService;
    private final SiteSettingService siteSettingService;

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
        sb.append("    <link>").append("https://localhost").append("</link>\n");
        sb.append("    <description>").append(escapeXml(siteDesc)).append("</description>\n");
        sb.append("    <language>zh-CN</language>\n");
        sb.append("    <atom:link href=\"/api/rss\" rel=\"self\" type=\"application/rss+xml\"/>\n");

        for (ArticleResponse a : articles) {
            sb.append("    <item>\n");
            sb.append("      <title>").append(escapeXml(a.getTitle())).append("</title>\n");
            sb.append("      <link>/articles/").append(a.getId()).append("</link>\n");
            sb.append("      <guid>/articles/").append(a.getId()).append("</guid>\n");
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
