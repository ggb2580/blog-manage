package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.PageParams;
import com.blog.common.Result;
import com.blog.entity.Article;
import com.blog.entity.LoginLog;
import com.blog.entity.VisitLog;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.LoginLogMapper;
import com.blog.mapper.VisitLogMapper;
import com.blog.service.VisitLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

import java.net.URI;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/access")
@RequiredArgsConstructor
public class AdminAccessController {

    private final LoginLogMapper loginLogMapper;
    private final VisitLogMapper visitLogMapper;
    private final VisitLogService visitLogService;
    private final ArticleMapper articleMapper;

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalVisits", visitLogService.getTotalVisits());
        stats.put("todayVisits", visitLogService.getTodayVisits());
        stats.put("totalLogins", loginLogMapper.selectCount(new LambdaQueryWrapper<>()));
        stats.put("failedLogins", loginLogMapper.selectCount(
                new LambdaQueryWrapper<LoginLog>().eq(LoginLog::getSuccess, false)));
        return Result.success(stats);
    }

    /** 访问趋势（默认近 14 天，可用 days 指定 7~90 天）、热门文章、来源域名与独立访客数 */
    @GetMapping("/analytics")
    public Result<Map<String, Object>> analytics(@RequestParam(defaultValue = "14") int days) {
        Map<String, Object> data = new HashMap<>();
        int safeDays = safeDays(days);

        // 按日统计，缺失日期补 0
        Map<String, Long> dayCounts = new HashMap<>();
        for (Map<String, Object> row : visitLogMapper.selectDailyVisits(safeDays - 1)) {
            dayCounts.put(String.valueOf(row.get("day")), ((Number) row.get("count")).longValue());
        }
        LocalDate today = LocalDate.now();
        List<Map<String, Object>> daily = new ArrayList<>();
        for (int i = safeDays - 1; i >= 0; i--) {
            String day = today.minusDays(i).format(DateTimeFormatter.ISO_LOCAL_DATE);
            daily.add(Map.of("day", day, "count", dayCounts.getOrDefault(day, 0L)));
        }
        data.put("dailyVisits", daily);
        data.put("days", safeDays);

        // 热门文章：按访问记录聚合后补全标题
        List<Map<String, Object>> topIds = visitLogMapper.selectTopArticleIds();
        List<Long> ids = topIds.stream()
                .map(r -> ((Number) r.get("article_id")).longValue()).collect(Collectors.toList());
        Map<Long, String> titles = ids.isEmpty() ? Map.of() : articleMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Article::getId, Article::getTitle, (a, b) -> a));
        List<Map<String, Object>> topArticles = new ArrayList<>();
        for (Map<String, Object> row : topIds) {
            Long id = ((Number) row.get("article_id")).longValue();
            topArticles.add(Map.of("articleId", id, "title", titles.getOrDefault(id, "已删除文章"),
                    "views", ((Number) row.get("views")).longValue()));
        }
        data.put("topArticles", topArticles);

        // 来源域名聚合（忽略无法解析的 referer 与搜索引擎以外的空值）
        Map<String, Long> refererCounts = new LinkedHashMap<>();
        for (Map<String, Object> row : visitLogMapper.selectReferers()) {
            String host = extractHost(String.valueOf(row.get("referer")));
            if (host == null) continue;
            refererCounts.merge(host, ((Number) row.get("count")).longValue(), Long::sum);
        }
        List<Map<String, Object>> topReferers = refererCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(8)
                .map(e -> Map.<String, Object>of("host", e.getKey(), "count", e.getValue()))
                .collect(Collectors.toList());
        data.put("topReferers", topReferers);
        data.put("uniqueVisitors", visitLogMapper.countDistinctIps());
        return Result.success(data);
    }

    /** 趋势天数限制在 1~90 天，避免一次查询过大范围 */
    static int safeDays(int days) {
        return Math.min(Math.max(days, 1), 90);
    }

    private static String extractHost(String url) {
        try {
            String host = new URI(url).getHost();
            return host == null || host.isBlank() ? null : host.toLowerCase(Locale.ROOT);
        } catch (Exception e) {
            return null;
        }
    }

    @GetMapping("/login-logs")
    public Result<Page<LoginLog>> loginLogs(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "20") int size,
                                             @RequestParam(required = false) String start,
                                             @RequestParam(required = false) String end,
                                             @RequestParam(required = false) String keyword) {
        Page<LoginLog> p = loginLogMapper.selectPage(
                new Page<>(PageParams.page(page), PageParams.size(size)),
                buildLoginLogQuery(start, end, keyword).orderByDesc(LoginLog::getCreatedAt)
        );
        return Result.success(p);
    }

    @GetMapping("/visit-logs")
    public Result<Page<VisitLog>> visitLogs(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "20") int size,
                                             @RequestParam(required = false) String start,
                                             @RequestParam(required = false) String end,
                                             @RequestParam(required = false) String keyword) {
        Page<VisitLog> p = visitLogMapper.selectPage(
                new Page<>(PageParams.page(page), PageParams.size(size)),
                buildVisitLogQuery(start, end, keyword).orderByDesc(VisitLog::getCreatedAt)
        );
        return Result.success(p);
    }

    /** 解析 yyyy-MM-dd 日期，非法或空值返回 null（忽略该筛选条件） */
    static LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDate.parse(value.trim());
        } catch (Exception e) {
            return null;
        }
    }

    static LambdaQueryWrapper<VisitLog> buildVisitLogQuery(String start, String end, String keyword) {
        LocalDate from = parseDate(start);
        LocalDate to = parseDate(end);
        String kw = keyword == null ? null : keyword.trim();
        LambdaQueryWrapper<VisitLog> q = new LambdaQueryWrapper<>();
        if (from != null) q.ge(VisitLog::getCreatedAt, from.atStartOfDay());
        if (to != null) q.lt(VisitLog::getCreatedAt, to.plusDays(1).atStartOfDay());
        if (kw != null && !kw.isEmpty()) {
            q.and(w -> w.like(VisitLog::getPageUrl, kw)
                    .or().like(VisitLog::getIpAddress, kw)
                    .or().like(VisitLog::getReferer, kw));
        }
        return q;
    }

    static LambdaQueryWrapper<LoginLog> buildLoginLogQuery(String start, String end, String keyword) {
        LocalDate from = parseDate(start);
        LocalDate to = parseDate(end);
        String kw = keyword == null ? null : keyword.trim();
        LambdaQueryWrapper<LoginLog> q = new LambdaQueryWrapper<>();
        if (from != null) q.ge(LoginLog::getCreatedAt, from.atStartOfDay());
        if (to != null) q.lt(LoginLog::getCreatedAt, to.plusDays(1).atStartOfDay());
        if (kw != null && !kw.isEmpty()) {
            q.and(w -> w.like(LoginLog::getUsername, kw)
                    .or().like(LoginLog::getIpAddress, kw)
                    .or().like(LoginLog::getUserAgent, kw));
        }
        return q;
    }

    /** 导出访问明细为 UTF-8 BOM CSV（Excel 直接打开不乱码），支持与列表一致的日期/关键词筛选 */
    @GetMapping(value = "/visit-logs/export", produces = "text/csv; charset=UTF-8")
    public ResponseEntity<byte[]> exportVisitLogs(@RequestParam(required = false) String start,
                                                   @RequestParam(required = false) String end,
                                                   @RequestParam(required = false) String keyword) {
        List<VisitLog> logs = visitLogMapper.selectList(
                buildVisitLogQuery(start, end, keyword)
                        .orderByDesc(VisitLog::getCreatedAt)
                        .last("LIMIT 5000"));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"visit-logs.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(buildVisitLogsCsv(logs).getBytes(StandardCharsets.UTF_8));
    }

    static String buildVisitLogsCsv(List<VisitLog> logs) {
        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append("时间,页面,文章ID,IP,来源,User-Agent\n");
        for (VisitLog l : logs) {
            csv.append(escapeCsv(l.getCreatedAt() == null ? "" : l.getCreatedAt().toString())).append(',')
                    .append(escapeCsv(l.getPageUrl())).append(',')
                    .append(escapeCsv(l.getArticleId() == null ? "" : l.getArticleId().toString())).append(',')
                    .append(escapeCsv(l.getIpAddress())).append(',')
                    .append(escapeCsv(l.getReferer())).append(',')
                    .append(escapeCsv(l.getUserAgent())).append('\n');
        }
        return csv.toString();
    }

    /** 导出登录记录为 UTF-8 BOM CSV，支持与登录记录列表一致的日期/关键词筛选 */
    @GetMapping(value = "/login-logs/export", produces = "text/csv; charset=UTF-8")
    public ResponseEntity<byte[]> exportLoginLogs(@RequestParam(required = false) String start,
                                                  @RequestParam(required = false) String end,
                                                  @RequestParam(required = false) String keyword) {
        List<LoginLog> logs = loginLogMapper.selectList(
                buildLoginLogQuery(start, end, keyword)
                        .orderByDesc(LoginLog::getCreatedAt)
                        .last("LIMIT 5000"));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"login-logs.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(buildLoginLogsCsv(logs).getBytes(StandardCharsets.UTF_8));
    }

    static String buildLoginLogsCsv(List<LoginLog> logs) {
        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append("时间,用户名,IP,结果,失败原因,User-Agent\n");
        for (LoginLog l : logs) {
            csv.append(escapeCsv(l.getCreatedAt() == null ? "" : l.getCreatedAt().toString())).append(',')
                    .append(escapeCsv(l.getUsername())).append(',')
                    .append(escapeCsv(l.getIpAddress())).append(',')
                    .append(escapeCsv(Boolean.TRUE.equals(l.getSuccess()) ? "成功" : "失败")).append(',')
                    .append(escapeCsv(l.getFailReason())).append(',')
                    .append(escapeCsv(l.getUserAgent())).append('\n');
        }
        return csv.toString();
    }

    static String escapeCsv(String value) {
        if (value == null) return "";
        String v = value;
        // 防止以公式字符开头的单元格在 Excel 中被当作公式执行
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
