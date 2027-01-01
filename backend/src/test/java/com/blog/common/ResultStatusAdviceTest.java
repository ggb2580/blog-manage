package com.blog.common;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;

class ResultStatusAdviceTest {

    @Test
    void mapsBusinessErrorCodesToHttpStatus() {
        ResultStatusAdvice advice = new ResultStatusAdvice();
        for (int code : new int[]{400, 404, 405}) {
            MockHttpServletResponse servletResponse = new MockHttpServletResponse();
            Result<?> body = advice.beforeBodyWrite(Result.error(code, "err"), null, null, null,
                    new ServletServerHttpRequest(new MockHttpServletRequest("GET", "/api/admin/x")),
                    new ServletServerHttpResponse(servletResponse));
            assertEquals(code, servletResponse.getStatus());
            assertEquals(code, body.getCode());
        }
    }

    @Test
    void keepsSuccessAndAuthErrorsUntouched() {
        ResultStatusAdvice advice = new ResultStatusAdvice();
        for (int code : new int[]{200, 401, 500}) {
            MockHttpServletResponse servletResponse = new MockHttpServletResponse();
            advice.beforeBodyWrite(Result.error(code, "msg"), null, null, null,
                    new ServletServerHttpRequest(new MockHttpServletRequest("POST", "/api/auth/login")),
                    new ServletServerHttpResponse(servletResponse));
            assertEquals(HttpStatus.OK.value(), servletResponse.getStatus());
        }
    }
}
