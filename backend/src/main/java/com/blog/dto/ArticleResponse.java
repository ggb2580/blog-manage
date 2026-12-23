package com.blog.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ArticleResponse {
    private Long id;
    private String title;
    private String summary;
    private String coverImage;
    private String status;
    private Boolean isPublic;
    private Integer viewCount;
    private Long categoryId;
    private String categoryName;
    private List<String> tags;
    private List<Long> tagIds;
    private String contentMd;
    private String contentHtml;
    private String slug;
    private LocalDateTime publishAt;
    private Boolean isPinned;
    private Boolean isFeatured;
    private LocalDateTime deletedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
