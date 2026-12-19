package com.blog.common;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ResultTest {

    @Test
    void shouldCreateSuccessResult() {
        Result<String> result = Result.success("hello");
        assertEquals(200, result.getCode());
        assertEquals("success", result.getMessage());
        assertEquals("hello", result.getData());
    }

    @Test
    void shouldCreateErrorResult() {
        Result<Void> result = Result.error("出错了");
        assertEquals(400, result.getCode());
        assertEquals("出错了", result.getMessage());
    }

    @Test
    void shouldCreateErrorResultWithCode() {
        Result<Void> result = Result.error(500, "服务器错误");
        assertEquals(500, result.getCode());
        assertEquals("服务器错误", result.getMessage());
    }
}
