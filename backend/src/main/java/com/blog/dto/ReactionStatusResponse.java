package com.blog.dto;

import lombok.Data;

@Data
public class ReactionStatusResponse {
    private long likes;
    private long favorites;
    private boolean liked;
    private boolean favorited;
}
