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
}
