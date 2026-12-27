package com.blog.controller;

import com.blog.dto.FriendLinkApplyRequest;
import com.blog.entity.FriendLink;
import com.blog.mapper.FriendLinkMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminFriendLinkControllerTest {

    @Mock
    private FriendLinkMapper friendLinkMapper;
    @InjectMocks
    private AdminFriendLinkController controller;

    private FriendLinkApplyRequest request(String name, String url, String description) {
        FriendLinkApplyRequest r = new FriendLinkApplyRequest();
        r.setName(name);
        r.setUrl(url);
        r.setDescription(description);
        return r;
    }

    @Test
    void updateTrimsFieldsAndPersistsExistingLink() {
        FriendLink link = new FriendLink();
        link.setId(7L);
        link.setName("旧名称");
        link.setUrl("https://old.example.com");
        link.setStatus("pending");
        when(friendLinkMapper.selectById(7L)).thenReturn(link);

        var result = controller.update(7L, request("  新名称  ", "  https://new.example.com/blog  ", "  简介  "));

        assertEquals(200, result.getCode());
        assertEquals("新名称", result.getData().getName());
        assertEquals("https://new.example.com/blog", result.getData().getUrl());
        assertEquals("简介", result.getData().getDescription());
        assertEquals("pending", result.getData().getStatus());
        verify(friendLinkMapper).updateById(link);
    }

    @Test
    void updateRejectsMissingLinkWithoutWriting() {
        when(friendLinkMapper.selectById(99L)).thenReturn(null);

        assertEquals(404, controller.update(99L, request("名称", "https://example.com", "")).getCode());
        verify(friendLinkMapper, never()).updateById(any(FriendLink.class));
    }

    @Test
    void requestRejectsUnsafeUrlSchemes() {
        assertFalse(request("x", "javascript:alert(1)", "").isSafeUrl());
        assertFalse(request("x", "https://", "").isSafeUrl());
        assertTrue(request("x", "https://example.com", "").isSafeUrl());
        assertTrue(request("x", "http://localhost:8080", "").isSafeUrl());
    }
}
