package com.blog.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FriendLinkApplyRequestTest {

    private boolean safe(String url) {
        FriendLinkApplyRequest req = new FriendLinkApplyRequest();
        req.setUrl(url);
        return req.isSafeUrl();
    }

    @Test
    void acceptsHttpAndHttpsWithHost() {
        assertTrue(safe("https://example.com"));
        assertTrue(safe("http://localhost:8080/blog"));
    }

    @Test
    void rejectsUnsafeUrls() {
        assertFalse(safe("javascript:alert(1)"));
        assertFalse(safe("https://"));
        assertFalse(safe("https://example.com:99999"));
        assertFalse(safe("data:text/html,<script>"));
        assertFalse(safe("https://example.com\" onmouseover=\"alert(1)"));
    }
}
