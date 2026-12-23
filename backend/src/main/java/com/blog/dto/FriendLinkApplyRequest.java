package com.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class FriendLinkApplyRequest {
    @NotBlank(message = "站点名称不能为空")
    @Size(max = 50, message = "站点名称不能超过 50 字")
    private String name;

    @NotBlank(message = "站点地址不能为空")
    @Pattern(regexp = "^https?://[^\\s]+$", message = "请输入以 http:// 或 https:// 开头的完整地址")
    @Size(max = 255)
    private String url;

    @Size(max = 200, message = "站点简介不能超过 200 字")
    private String description;
}
