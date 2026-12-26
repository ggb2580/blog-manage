package com.blog.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 前台公开评论 DTO：只暴露展示所需字段，绝不返回 authorEmail / ipAddress / status 等隐私或内部字段
 */
@Data
public class CommentResponse {
    private Long id;
    private Long parentId;
    private String authorName;
    private String content;
    private Boolean isAdmin;
    private LocalDateTime createdAt;
    private List<CommentResponse> replies;
}
