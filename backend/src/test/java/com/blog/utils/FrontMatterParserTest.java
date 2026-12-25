package com.blog.utils;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FrontMatterParserTest {

    @Test
    void shouldParseTitleFromFrontMatter() {
        String md = "---\ntitle: 测试文章\ndate: 2024-01-01\n---\n\n文章内容";
        FrontMatterParser.ParsedResult result = FrontMatterParser.parse(md);
        assertEquals("测试文章", result.getTitle());
        assertEquals("文章内容", result.getContent().trim());
    }

    @Test
    void shouldParseTitleFromHeadingWhenNoFrontMatter() {
        String md = "# 标题\n\n正文内容";
        FrontMatterParser.ParsedResult result = FrontMatterParser.parse(md);
        assertEquals("标题", result.getTitle());
    }

    @Test
    void shouldParseTags() {
        String md = "---\ntitle: 标签测试\ntags:\n  - Java\n  - Spring\n---\n\n内容";
        FrontMatterParser.ParsedResult result = FrontMatterParser.parse(md);
        assertEquals(2, result.getTags().size());
        assertTrue(result.getTags().contains("Java"));
        assertTrue(result.getTags().contains("Spring"));
    }

    @Test
    void shouldParseCategory() {
        String md = "---\ntitle: 分类测试\ncategory: 技术\n---\n\n内容";
        FrontMatterParser.ParsedResult result = FrontMatterParser.parse(md);
        assertEquals("技术", result.getCategory());
    }

    @Test
    void shouldHandlePlainMarkdown() {
        String md = "纯文本内容，没有 front-matter";
        FrontMatterParser.ParsedResult result = FrontMatterParser.parse(md);
        assertNull(result.getTitle());
        assertEquals(md.trim(), result.getContent());
    }

    @Test
    void shouldParseInlineTags() {
        String md = "---\ntitle: 内联标签\ntags: [Java, Vue, Docker]\n---\n\n内容";
        FrontMatterParser.ParsedResult result = FrontMatterParser.parse(md);
        assertEquals(3, result.getTags().size());
        assertTrue(result.getTags().contains("Vue"));
    }

    @Test
    void shouldNotTreatOtherYamlListsAsTags() {
        String md = "---\ntitle: 多列表\ncategories:\n  - 不应算作标签\ntags:\n  - Java\n  - Vite\n---\n\n内容";
        FrontMatterParser.ParsedResult result = FrontMatterParser.parse(md);
        assertEquals(java.util.List.of("Java", "Vite"), result.getTags());
    }

    @Test
    void shouldHandleMalformedInlineTagsWithoutException() {
        String md = "---\ntitle: 容错\ntags: [Java, Spring\n---\n\n内容";
        FrontMatterParser.ParsedResult result = FrontMatterParser.parse(md);
        assertEquals(java.util.List.of("Java", "Spring"), result.getTags());
    }
}
