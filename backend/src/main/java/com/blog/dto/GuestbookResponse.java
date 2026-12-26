package com.blog.dto;

import lombok.Data;

import java.time.LocalDateTime;

/** 公开留言 DTO，不含邮箱与 IP */
@Data
public class GuestbookResponse {
    private Long id;
    private String authorName;
    private String content;
    private LocalDateTime createdAt;
    /** 管理员回复（无回复为 null） */
    private String replyContent;
    private LocalDateTime repliedAt;
}
