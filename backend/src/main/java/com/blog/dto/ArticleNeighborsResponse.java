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
        private String slug;

        public ArticleNav(Long id, String title) {
            this(id, title, null);
        }

        public ArticleNav(Long id, String title, String slug) {
            this.id = id;
            this.title = title;
            this.slug = slug;
        }
    }
}
