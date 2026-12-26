package com.blog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("comments")
public class Comment {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long articleId;

    private Long parentId;

    private String authorName;

    private String authorEmail;

    private String content;

    private String status;

    /** 是否为站长回复（后台回复自动通过并带站长标识） */
    private Boolean isAdmin;

    private String ipAddress;

    @TableField(exist = false)
    private List<Comment> replies;

    @TableField(exist = false)
    private String articleTitle;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
