package com.blog.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.net.URI;
import java.net.URISyntaxException;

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

    /** 严格校验 http/https URL，阻止 javascript: 等伪协议与缺少主机名的地址进入前台 href */
    @AssertTrue(message = "站点地址无效，请填写完整的 http/https 网址")
    public boolean isSafeUrl() {
        if (url == null || url.isBlank()) return true; // 由 @NotBlank 报错
        try {
            URI uri = new URI(url.trim());
            return ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null && !uri.getHost().isBlank()
                    && uri.getPort() >= -1 && uri.getPort() <= 65535;
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
