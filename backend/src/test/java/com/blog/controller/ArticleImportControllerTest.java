package com.blog.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ArticleImportControllerTest {

    @Test
    void makeSummaryCollapsesWhitespaceAndStripsMarkdown() {
        String summary = ArticleImportController.makeSummary("# 标题\n\n**加粗** `代码` ![图](a.png) [链接](b.com)\n- 列表");
        assertFalse(summary.contains("\n"));
        assertFalse(summary.contains("**"));
        assertFalse(summary.contains("![图]"));
        assertTrue(summary.contains("标题"));
    }

    @Test
    void makeSummaryTruncatesLongContent() {
        String summary = ArticleImportController.makeSummary("内".repeat(500));
        assertEquals(203, summary.length());
        assertTrue(summary.endsWith("..."));
    }
}
