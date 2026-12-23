package com.blog.config;

import com.blog.entity.OperationLog;
import com.blog.mapper.OperationLogMapper;
import com.blog.utils.IpUtils;
import com.blog.utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** 记录后台所有写操作（非 GET/HEAD/OPTIONS）用于审计追踪 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditLogInterceptor implements HandlerInterceptor {

    private static final String START_ATTR = "audit:start";

    private final OperationLogMapper operationLogMapper;
    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String method = request.getMethod();
        if (!"GET".equalsIgnoreCase(method) && !"HEAD".equalsIgnoreCase(method) && !"OPTIONS".equalsIgnoreCase(method)) {
            request.setAttribute(START_ATTR, System.currentTimeMillis());
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        if (request.getAttribute(START_ATTR) == null) return;
        try {
            OperationLog entry = new OperationLog();
            entry.setUsername(resolveUsername(request));
            entry.setAction(request.getMethod() + " " + request.getRequestURI());
            String query = request.getQueryString();
            entry.setTarget(query != null && query.length() <= 190 ? query : null);
            entry.setIpAddress(IpUtils.getClientIp(request));
            entry.setStatus(response.getStatus());
            operationLogMapper.insert(entry);
        } catch (Exception e) {
            log.warn("记录后台操作日志失败: {}", e.getMessage());
        }
    }

    private String resolveUsername(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) return null;
        try {
            return jwtUtil.parseToken(auth.substring(7)).get("username", String.class);
        } catch (Exception e) {
            return null;
        }
    }
}
