package com.blog.dto;

import lombok.Data;

import java.util.List;

@Data
public class BatchArticleRequest {
    private List<Long> ids;
    /** delete / pin / unpin / publish / draft */
    private String action;
}
