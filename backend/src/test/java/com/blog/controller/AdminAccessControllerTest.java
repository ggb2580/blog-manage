package com.blog.controller;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.blog.entity.LoginLog;
import com.blog.entity.VisitLog;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class AdminAccessControllerTest {

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, VisitLog.class);
        TableInfoHelper.initTableInfo(assistant, LoginLog.class);
    }

    @Test
    void escapeCsvProtectsAgainstFormulaInjection() {
        assertEquals("'=cmd|calc", AdminAccessController.escapeCsv("=cmd|calc"));
        assertEquals("'+123", AdminAccessController.escapeCsv("+123"));
        assertEquals("\"a,b\"", AdminAccessController.escapeCsv("a,b"));
        assertEquals("\"say \"\"hi\"\"\"", AdminAccessController.escapeCsv("say \"hi\""));
        assertEquals("", AdminAccessController.escapeCsv(null));
        assertEquals("normal", AdminAccessController.escapeCsv("normal"));
    }

    @Test
    void parseDateHandlesValidInvalidAndBlank() {
        assertEquals(LocalDate.of(2026, 12, 1), AdminAccessController.parseDate("2026-12-01"));
        assertEquals(LocalDate.of(2026, 12, 1), AdminAccessController.parseDate(" 2026-12-01 "));
        assertNull(AdminAccessController.parseDate(""));
        assertNull(AdminAccessController.parseDate(null));
        assertNull(AdminAccessController.parseDate("2026-13-99"));
        assertNull(AdminAccessController.parseDate("not-a-date"));
    }

    @Test
    void safeDaysClampsToSupportedRange() {
        assertEquals(1, AdminAccessController.safeDays(0));
        assertEquals(1, AdminAccessController.safeDays(-30));
        assertEquals(14, AdminAccessController.safeDays(14));
        assertEquals(90, AdminAccessController.safeDays(365));
    }

    @Test
    void buildVisitLogQueryAppliesInclusiveDateRangeAndKeyword() {
        LambdaQueryWrapper<VisitLog> wrapper = AdminAccessController.buildVisitLogQuery("2026-12-01", "2026-12-07", "  /posts/  ");
        String sql = wrapper.getSqlSegment();
        assertTrue(sql.contains("created_at >="));
        assertTrue(sql.contains("created_at <"));
        assertTrue(sql.contains("LIKE"));
        String params = wrapper.getParamNameValuePairs().values().toString();
        assertTrue(params.contains("2026-12-01T00:00"));
        // 结束日期按次日零点开区间，保证包含 12-07 全天
        assertTrue(params.contains("2026-12-08T00:00"));
        assertTrue(params.contains("%/posts/%"));
    }

    @Test
    void buildLoginLogQueryIgnoresEmptyFilters() {
        LambdaQueryWrapper<LoginLog> wrapper = AdminAccessController.buildLoginLogQuery(null, "  ", " ");
        String sql = wrapper.getSqlSegment();
        assertFalse(sql.contains("created_at"));
        assertFalse(sql.contains("LIKE"));
    }

    @Test
    void loginLogsCsvIncludesHeaderStatusAndEscapesSuspiciousValues() {
        LoginLog ok = new LoginLog();
        ok.setCreatedAt(java.time.LocalDateTime.of(2026, 12, 26, 9, 30));
        ok.setUsername("admin");
        ok.setIpAddress("127.0.0.1");
        ok.setSuccess(true);
        ok.setUserAgent("Mozilla/5.0 (Windows NT 10.0)");

        LoginLog bad = new LoginLog();
        bad.setCreatedAt(java.time.LocalDateTime.of(2026, 12, 26, 9, 31));
        bad.setUsername("=HYPERLINK(\"http://evil\")");
        bad.setIpAddress("10.0.0.2");
        bad.setSuccess(false);
        bad.setFailReason("密码错误");
        bad.setUserAgent("curl, \"probe\"");

        String csv = AdminAccessController.buildLoginLogsCsv(java.util.List.of(ok, bad));
        assertTrue(csv.startsWith("\uFEFF时间,用户名,IP,结果,失败原因,User-Agent\n"));
        assertTrue(csv.contains("2026-12-26T09:30,admin,127.0.0.1,成功,,"));
        assertTrue(csv.contains(",失败,密码错误,"));
        // 公式注入防护 + 引号/逗号转义
        assertTrue(csv.contains("'=HYPERLINK("));
        assertTrue(csv.contains("\"curl, \"\"probe\"\"\""));
        assertEquals(3, csv.split("\n").length);
    }

    @Test
    void visitLogsCsvRendersNullTimestampsAsBlank() {
        VisitLog log = new VisitLog();
        log.setPageUrl("/posts/1");
        log.setIpAddress("127.0.0.1");
        String csv = AdminAccessController.buildVisitLogsCsv(java.util.List.of(log));
        assertTrue(csv.startsWith("\uFEFF时间,页面,文章ID,IP,来源,User-Agent\n"));
        assertTrue(csv.contains(",/posts/1,,127.0.0.1,,"));
        assertFalse(csv.contains("null"));
    }
}
