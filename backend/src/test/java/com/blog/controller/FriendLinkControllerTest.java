package com.blog.controller;

import com.blog.common.Result;
import com.blog.dto.FriendLinkApplyRequest;
import com.blog.entity.FriendLink;
import com.blog.mapper.FriendLinkMapper;
import com.blog.service.MailService;
import com.blog.service.RateLimitService;
import com.blog.service.SensitiveWordService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FriendLinkControllerTest {

    @Mock private FriendLinkMapper friendLinkMapper;
    @Mock private RateLimitService rateLimitService;
    @Mock private MailService mailService;
    @Mock private SensitiveWordService sensitiveWordService;
    @Mock private HttpServletRequest servletRequest;

    @Test
    void applyRejectsDuplicateUrl() {
        when(servletRequest.getRemoteAddr()).thenReturn("127.0.0.1");
        when(friendLinkMapper.selectCount(any())).thenReturn(1L);
        FriendLinkController controller = new FriendLinkController(friendLinkMapper, rateLimitService, mailService, sensitiveWordService);
        FriendLinkApplyRequest req = new FriendLinkApplyRequest();
        req.setName("站点");
        req.setUrl("https://example.com");
        req.setDescription("描述");

        Result<Void> result = controller.apply(req, servletRequest);

        assertEquals(400, result.getCode());
        verify(friendLinkMapper, never()).insert(any(FriendLink.class));
        verify(mailService, never()).notifyAdmin(any(), any());
    }

    @Test
    void applyInsertsPendingLinkWhenNew() {
        when(servletRequest.getRemoteAddr()).thenReturn("127.0.0.1");
        when(friendLinkMapper.selectCount(any())).thenReturn(0L);
        FriendLinkController controller = new FriendLinkController(friendLinkMapper, rateLimitService, mailService, sensitiveWordService);
        FriendLinkApplyRequest req = new FriendLinkApplyRequest();
        req.setName(" 站点 ");
        req.setUrl(" https://example.com ");
        req.setDescription("描述");

        Result<Void> result = controller.apply(req, servletRequest);

        assertEquals(200, result.getCode());
        org.mockito.ArgumentCaptor<FriendLink> captor = org.mockito.ArgumentCaptor.forClass(FriendLink.class);
        verify(friendLinkMapper).insert(captor.capture());
        assertEquals("站点", captor.getValue().getName());
        assertEquals("https://example.com", captor.getValue().getUrl());
        assertEquals("pending", captor.getValue().getStatus());
        verify(sensitiveWordService).check("站点");
    }
}
