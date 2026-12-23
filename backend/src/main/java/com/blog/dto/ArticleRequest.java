package com.blog.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ArticleRequest {
    @NotBlank(message = "标题不能为空")
    private String title;

    private String summary;

    private String coverImage;

    private Long categoryId;

    private String status;

    private Boolean isPublic;

    @NotBlank(message = "文章内容不能为空")
    private String contentMd;

    private List<Long> tagIds;

    private String slug;
    private LocalDateTime publishAt;
    private Boolean isPinned;
    private Boolean isFeatured;
}
