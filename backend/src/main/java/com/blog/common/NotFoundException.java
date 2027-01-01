package com.blog.common;

/** 资源不存在异常：由全局异常处理器统一映射为 HTTP 404 */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
