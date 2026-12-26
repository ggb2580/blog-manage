package com.blog.dto;

import lombok.Data;

import java.util.List;

/** 通用批量 ID 请求体 */
@Data
public class IdListRequest {
    private List<Long> ids;
}
