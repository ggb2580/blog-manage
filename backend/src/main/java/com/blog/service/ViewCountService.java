package com.blog.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.blog.entity.Article;
import com.blog.mapper.ArticleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class ViewCountService {

    private static final String VIEW_COUNT_KEY = "article:view:";
    private static final long CACHE_TTL = 24;
    private static final long FLUSH_INTERVAL = 60000;

    private final RedisTemplate<String, Object> redisTemplate;
    private final ArticleMapper articleMapper;

    public void incrementViewCount(Long articleId) {
        String key = VIEW_COUNT_KEY + articleId;
        redisTemplate.opsForValue().increment(key);
        redisTemplate.expire(key, CACHE_TTL, TimeUnit.HOURS);
    }

    public int getViewCount(Long articleId) {
        String key = VIEW_COUNT_KEY + articleId;
        Object val = redisTemplate.opsForValue().get(key);
        if (val instanceof Integer) {
            return (Integer) val;
        }
        if (val instanceof Long) {
            return ((Long) val).intValue();
        }
        // Fallback to database
        com.blog.entity.Article article = articleMapper.selectById(articleId);
        return article != null ? article.getViewCount() : 0;
    }

    @Scheduled(fixedRate = FLUSH_INTERVAL)
    public void flushViewCountsToDb() {
        Set<String> keys = redisTemplate.keys(VIEW_COUNT_KEY + "*");
        if (keys == null || keys.isEmpty()) return;

        for (String key : keys) {
            Long articleId = Long.parseLong(key.substring(VIEW_COUNT_KEY.length()));
            Object val = redisTemplate.opsForValue().get(key);
            int count = 0;
            if (val instanceof Integer) count = (Integer) val;
            else if (val instanceof Long) count = ((Long) val).intValue();

            if (count > 0) {
                articleMapper.update(null,
                        new LambdaUpdateWrapper<Article>()
                                .setSql("view_count = view_count + " + count)
                                .eq(Article::getId, articleId));
                redisTemplate.delete(key);
            }
        }
    }
}
