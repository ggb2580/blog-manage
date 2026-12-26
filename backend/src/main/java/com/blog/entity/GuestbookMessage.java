package com.blog.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("guestbook_messages")
public class GuestbookMessage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String authorName;
    private String authorEmail;
    private String content;
    private String status;
    private String ipAddress;
    /** 管理员回复内容（前台展示） */
    private String replyContent;
    private LocalDateTime repliedAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
