package com.blog.dto;

import lombok.Data;

import java.util.List;

@Data
public class BatchGuestbookRequest {
    private List<Long> ids;
    private String action;
}
