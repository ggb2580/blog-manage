package com.blog.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DashboardResponse {
    private long totalArticles;
    private long publishedArticles;
    private long draftArticles;
    private long privateArticles;
    private int totalViews;
    private long categoryCount;
    private long tagCount;
    private long totalComments;
    private long pendingComments;
    private long pendingGuestbook;
    private long pendingFriendLinks;
    private long recycleBinCount;
    private List<RecentArticle> recentArticles;
    private List<TopArticle> topArticles;
    private List<MonthlyCount> monthlyTrend;

    @Data
    public static class RecentArticle {
        private Long id;
        private String title;
        private String status;
        private Integer viewCount;
        private LocalDateTime createdAt;
    }

    @Data
    public static class TopArticle {
        private Long id;
        private String title;
        private int viewCount;
    }

    @Data
    public static class MonthlyCount {
        private String month;
        private long count;
    }
}
