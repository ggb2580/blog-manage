package com.blog.controller;

import com.blog.dto.GuestbookCreateRequest;
import com.blog.entity.GuestbookMessage;
import com.blog.mapper.GuestbookMessageMapper;
import com.blog.service.MailService;
import com.blog.service.RateLimitService;
import com.blog.service.SensitiveWordService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GuestbookControllerTest {

    @Mock private GuestbookMessageMapper guestbookMapper;
    @Mock private RateLimitService rateLimitService;
    @Mock private MailService mailService;
    @Mock private SensitiveWordService sensitiveWordService;
    @Mock private HttpServletRequest servletRequest;

    @Test
    void createRejectsSensitiveContentBeforeConsumingRateLimit() {
        GuestbookController controller = new GuestbookController(
                guestbookMapper, rateLimitService, mailService, sensitiveWordService);
        GuestbookCreateRequest req = new GuestbookCreateRequest();
        req.setAuthorName("访客");
        req.setContent("包含敏感词的内容");
        doThrow(new IllegalArgumentException("内容包含不允许的词语"))
                .when(sensitiveWordService).check(anyString());

        assertThrows(IllegalArgumentException.class,
                () -> controller.create(req, servletRequest));

        verify(rateLimitService, never()).check(anyString(), anyString(), anyInt(), anyLong(), anyString());
        verify(guestbookMapper, never()).insert(any(GuestbookMessage.class));
    }
}
