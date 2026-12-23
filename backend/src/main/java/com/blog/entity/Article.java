package com.blog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("articles")
public class Article {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String summary;

    private String coverImage;

    private Long categoryId;

    private String status;

    private Integer viewCount;

    private Boolean isPublic;

    private String slug;
    private LocalDateTime publishAt;
    private LocalDateTime deletedAt;
    private Boolean isPinned;
    private Boolean isFeatured;

    /** 正文冗余副本（MongoDB article_contents 为主）。默认不随列表查询加载，避免大正文拖慢列表。 */
    @TableField(select = false)
    private String contentMd;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
