package com.blog.dto;

import lombok.Data;

import java.util.List;

@Data
public class BatchCommentRequest {
    private List<Long> ids;
    private String action;
}
