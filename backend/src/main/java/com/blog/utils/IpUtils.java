package com.blog.utils;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 获取客户端真实 IP。
 * 仅在 app.trust-proxy=true（已部署在受信任的 Nginx 反代之后）时读取 X-Forwarded-For，
 * 否则一律使用 remoteAddr，避免公网请求伪造 XFF 绕过登录/评论限流。
 */
@Component
public class IpUtils {

    private static volatile boolean trustProxy = false;

    @Value("${app.trust-proxy:false}")
    public void setTrustProxy(boolean value) {
        trustProxy = value;
    }

    public static String getClientIp(HttpServletRequest request) {
        if (trustProxy) {
            String xff = request.getHeader("X-Forwarded-For");
            if (xff != null && !xff.isBlank()) {
                String first = xff.split(",")[0].trim();
                if (isValidIp(first)) {
                    return first;
                }
            }
            String realIp = request.getHeader("X-Real-IP");
            if (realIp != null && isValidIp(realIp.trim())) {
                return realIp.trim();
            }
        }
        String remote = request.getRemoteAddr();
        return remote == null ? "unknown" : remote;
    }

    private static boolean isValidIp(String value) {
        if (value.isEmpty() || value.length() > 45) {
            return false;
        }
        // IPv4 / IPv6 字符集，拒绝任意文本与换行
        return value.matches("[0-9a-fA-F:.]+") && !value.contains("..");
    }
}
