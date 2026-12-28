package com.blog.common;

import org.junit.jupiter.api.Test;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.multipart.MultipartException;
import java.io.IOException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void malformedJsonReturns400() {
        Result<Void> result = handler.handleUnreadableBody(mock(HttpMessageNotReadableException.class));
        assertEquals(400, result.getCode());
        assertEquals("请求体格式错误", result.getMessage());
    }

    @Test
    void typeMismatchReturns400() {
        MethodArgumentTypeMismatchException ex = mock(MethodArgumentTypeMismatchException.class);
        org.mockito.Mockito.when(ex.getName()).thenReturn("id");
        Result<Void> result = handler.handleTypeMismatch(ex);
        assertEquals(400, result.getCode());
        assertTrue(result.getMessage().contains("id"));
    }

    @Test
    void missingParameterReturns400() {
        Result<Void> result = handler.handleMissingParam(
                new MissingServletRequestParameterException("file", "MultipartFile"));
        assertEquals(400, result.getCode());
        assertTrue(result.getMessage().contains("file"));
    }

    @Test
    void methodNotSupportedReturns405() {
        Result<Void> result = handler.handleMethodNotSupported(
                new HttpRequestMethodNotSupportedException("POST"));
        assertEquals(405, result.getCode());
        assertTrue(result.getMessage().contains("POST"));
    }

    @Test
    void nonMultipartUploadReturns400() {
        Result<Void> result = handler.handleMultipart(
                new MultipartException("Current request is not a multipart request", new IOException("not multipart")));
        assertEquals(400, result.getCode());
        assertTrue(result.getMessage().contains("multipart"));
    }
}
