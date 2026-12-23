package com.blog.dto;

import lombok.Data;

/** 上一篇 / 下一篇导航 */
@Data
public class ArticleNeighborsResponse {
    private ArticleNav previous;
    private ArticleNav next;

    @Data
    public static class ArticleNav {
        private Long id;
        private String title;

        public ArticleNav(Long id, String title) {
            this.id = id;
            this.title = title;
        }
    }
}
