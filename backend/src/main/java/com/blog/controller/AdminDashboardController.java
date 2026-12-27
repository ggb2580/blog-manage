package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.common.Result;
import com.blog.dto.DashboardResponse;
import com.blog.entity.Article;
import com.blog.entity.Comment;
import com.blog.entity.FriendLink;
import com.blog.entity.GuestbookMessage;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.CategoryMapper;
import com.blog.mapper.CommentMapper;
import com.blog.mapper.FriendLinkMapper;
import com.blog.mapper.GuestbookMessageMapper;
import com.blog.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final ArticleMapper articleMapper;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;
    private final CommentMapper commentMapper;
    private final GuestbookMessageMapper guestbookMapper;
    private final FriendLinkMapper friendLinkMapper;

    @GetMapping
    public Result<DashboardResponse> dashboard() {
        DashboardResponse resp = new DashboardResponse();

        long totalArticles = articleMapper.selectCount(new LambdaQueryWrapper<>());
        long publishedArticles = articleMapper.selectCount(
                new LambdaQueryWrapper<Article>().eq(Article::getStatus, "published"));
        long draftArticles = articleMapper.selectCount(
                new LambdaQueryWrapper<Article>().eq(Article::getStatus, "draft"));
        long privateArticles = articleMapper.selectCount(
                new LambdaQueryWrapper<Article>().eq(Article::getStatus, "private"));

        Integer totalViews = articleMapper.selectList(
                new LambdaQueryWrapper<Article>().select(Article::getViewCount))
                .stream().mapToInt(a -> a.getViewCount() != null ? a.getViewCount() : 0).sum();

        long categoryCount = categoryMapper.selectCount(new LambdaQueryWrapper<>());
        long tagCount = tagMapper.selectCount(new LambdaQueryWrapper<>());

        long totalComments = commentMapper.selectCount(new LambdaQueryWrapper<>());
        long pendingComments = commentMapper.selectCount(
                new LambdaQueryWrapper<Comment>().eq(Comment::getStatus, "pending"));
        long pendingGuestbook = guestbookMapper.selectCount(
                new LambdaQueryWrapper<GuestbookMessage>().eq(GuestbookMessage::getStatus, "pending"));
        long pendingFriendLinks = friendLinkMapper.selectCount(
                new LambdaQueryWrapper<FriendLink>().eq(FriendLink::getStatus, "pending"));
        long recycleBinCount = articleMapper.selectCount(
                new LambdaQueryWrapper<Article>().isNotNull(Article::getDeletedAt));

        // Recent articles
        List<DashboardResponse.RecentArticle> recent = articleMapper.selectList(
                new LambdaQueryWrapper<Article>()
                        .orderByDesc(Article::getCreatedAt)
                        .last("LIMIT 10")
        ).stream().map(a -> {
            DashboardResponse.RecentArticle ra = new DashboardResponse.RecentArticle();
            ra.setId(a.getId());
            ra.setTitle(a.getTitle());
            ra.setStatus(a.getStatus());
            ra.setViewCount(a.getViewCount());
            ra.setCreatedAt(a.getCreatedAt());
            return ra;
        }).collect(Collectors.toList());

        // Top viewed articles
        List<DashboardResponse.TopArticle> top = articleMapper.selectList(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, "published")
                        .orderByDesc(Article::getViewCount)
                        .last("LIMIT 10")
        ).stream().map(a -> {
            DashboardResponse.TopArticle ta = new DashboardResponse.TopArticle();
            ta.setId(a.getId());
            ta.setTitle(a.getTitle());
            ta.setViewCount(a.getViewCount() != null ? a.getViewCount() : 0);
            return ta;
        }).collect(Collectors.toList());

        // Monthly publishing trend (last 12 months)
        LocalDate now = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");
        List<DashboardResponse.MonthlyCount> trend = new ArrayList<>();
        for (int i = 11; i >= 0; i--) {
            LocalDate m = now.minusMonths(i);
            String monthStr = m.format(fmt);
            long count = articleMapper.selectCount(
                    new LambdaQueryWrapper<Article>()
                            .eq(Article::getStatus, "published")
                            .apply("DATE_FORMAT(created_at, '%Y-%m') = {0}", monthStr)
            );
            DashboardResponse.MonthlyCount mc = new DashboardResponse.MonthlyCount();
            mc.setMonth(monthStr);
            mc.setCount(count);
            trend.add(mc);
        }

        resp.setTotalArticles(totalArticles);
        resp.setPublishedArticles(publishedArticles);
        resp.setDraftArticles(draftArticles);
        resp.setPrivateArticles(privateArticles);
        resp.setTotalViews(totalViews);
        resp.setCategoryCount(categoryCount);
        resp.setTagCount(tagCount);
        resp.setTotalComments(totalComments);
        resp.setPendingComments(pendingComments);
        resp.setPendingGuestbook(pendingGuestbook);
        resp.setPendingFriendLinks(pendingFriendLinks);
        resp.setRecycleBinCount(recycleBinCount);
        resp.setRecentArticles(recent);
        resp.setTopArticles(top);
        resp.setMonthlyTrend(trend);

        return Result.success(resp);
    }
}
