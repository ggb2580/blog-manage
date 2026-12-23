package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.Result;
import com.blog.entity.Article;
import com.blog.entity.LoginLog;
import com.blog.entity.VisitLog;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.LoginLogMapper;
import com.blog.mapper.VisitLogMapper;
import com.blog.service.VisitLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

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

    /** 访问趋势（近 14 天）、热门文章、来源域名与独立访客数 */
    @GetMapping("/analytics")
    public Result<Map<String, Object>> analytics() {
        Map<String, Object> data = new HashMap<>();

        // 近 14 天按日统计，缺失日期补 0
        Map<String, Long> dayCounts = new HashMap<>();
        for (Map<String, Object> row : visitLogMapper.selectDailyVisits()) {
            dayCounts.put(String.valueOf(row.get("day")), ((Number) row.get("count")).longValue());
        }
        LocalDate today = LocalDate.now();
        List<Map<String, Object>> daily = new ArrayList<>();
        for (int i = 13; i >= 0; i--) {
            String day = today.minusDays(i).format(DateTimeFormatter.ISO_LOCAL_DATE);
            daily.add(Map.of("day", day, "count", dayCounts.getOrDefault(day, 0L)));
        }
        data.put("dailyVisits", daily);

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
                                             @RequestParam(defaultValue = "20") int size) {
        Page<LoginLog> p = loginLogMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<LoginLog>().orderByDesc(LoginLog::getCreatedAt)
        );
        return Result.success(p);
    }

    @GetMapping("/visit-logs")
    public Result<Page<VisitLog>> visitLogs(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        Page<VisitLog> p = visitLogMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<VisitLog>().orderByDesc(VisitLog::getCreatedAt)
        );
        return Result.success(p);
    }
}
