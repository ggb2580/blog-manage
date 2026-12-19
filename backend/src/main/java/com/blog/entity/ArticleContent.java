package com.blog.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Document(collection = "article_contents")
public class ArticleContent {
    @Id
    private String id;

    private Long articleId;

    private String contentMd;

    private String contentHtml;

    private LocalDateTime updatedAt;
}
