package com.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.entity.VisitLog;
import com.blog.mapper.VisitLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class VisitLogService {

    private final VisitLogMapper visitLogMapper;

    public void logVisit(String pageUrl, Long articleId, String ipAddress, String userAgent, String referer) {
        VisitLog log = new VisitLog();
        // 请求头（User-Agent / Referer）长度不受控，超长会导致 INSERT 失败进而使文章访问 500
        log.setPageUrl(truncate(pageUrl, 500));
        log.setArticleId(articleId);
        log.setIpAddress(truncate(ipAddress, 45));
        log.setUserAgent(truncate(userAgent, 500));
        log.setReferer(truncate(referer, 500));
        visitLogMapper.insert(log);
    }

    static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) return value;
        return value.substring(0, maxLength);
    }

    public long getTotalVisits() {
        return visitLogMapper.selectCount(new LambdaQueryWrapper<>());
    }

    public long getTodayVisits() {
        return visitLogMapper.selectCount(
                new LambdaQueryWrapper<VisitLog>()
                        .apply("DATE(created_at) = CURDATE()")
        );
    }
}
