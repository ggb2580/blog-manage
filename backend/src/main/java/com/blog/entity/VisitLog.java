package com.blog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("visit_logs")
public class VisitLog {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String pageUrl;

    private Long articleId;

    private String ipAddress;

    private String userAgent;

    private String referer;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
