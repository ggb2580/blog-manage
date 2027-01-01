package com.blog.common;

import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * 让控制器直接返回的 Result.error(400/404/405, ...) 同步设置对应的 HTTP 状态码，
 * 避免业务校验失败却返回 HTTP 200 导致前端错误拦截器无法提示。
 * 401 特意不处理：登录接口用 Result.error(401) 传递"账号密码错误"，由登录页自行展示。
 */
@RestControllerAdvice
public class ResultStatusAdvice implements ResponseBodyAdvice<Result<?>> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return Result.class.isAssignableFrom(returnType.getParameterType());
    }

    @Override
    public Result<?> beforeBodyWrite(Result<?> body, MethodParameter returnType, MediaType selectedContentType,
                                     Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                     ServerHttpRequest request, ServerHttpResponse response) {
        if (body != null && (body.getCode() == 400 || body.getCode() == 404 || body.getCode() == 405)) {
            response.setStatusCode(HttpStatus.valueOf(body.getCode()));
        }
        return body;
    }
}
