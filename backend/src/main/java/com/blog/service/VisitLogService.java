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
        log.setPageUrl(pageUrl);
        log.setArticleId(articleId);
        log.setIpAddress(ipAddress);
        log.setUserAgent(userAgent);
        log.setReferer(referer);
        visitLogMapper.insert(log);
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
