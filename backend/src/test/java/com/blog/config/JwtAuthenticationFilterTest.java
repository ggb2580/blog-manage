package com.blog.config;

import com.blog.entity.User;
import com.blog.mapper.UserMapper;
import com.blog.utils.JwtUtil;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    private static final String SECRET = "test-secret-key-that-is-at-least-256-bits-long-1234567890";

    @Mock
    private UserMapper userMapper;
    @Mock
    private FilterChain filterChain;

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsTokenIssuedBeforePasswordChange() throws Exception {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 3600000);
        String oldHash = "$2a$10$oldHash";
        String newHash = "$2a$10$newHash";
        String token = jwtUtil.generateToken(1L, "admin", JwtUtil.tokenVersion(oldHash));

        User user = new User();
        user.setId(1L);
        user.setPasswordHash(newHash);
        when(userMapper.selectById(1L)).thenReturn(user);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        new JwtAuthenticationFilter(jwtUtil, userMapper).doFilter(request, new MockHttpServletResponse(), filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(any(), any());
    }

    @Test
    void acceptsCurrentToken() throws Exception {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 3600000);
        String hash = "$2a$10$currentHash";
        String token = jwtUtil.generateToken(1L, "admin", JwtUtil.tokenVersion(hash));

        User user = new User();
        user.setId(1L);
        user.setPasswordHash(hash);
        when(userMapper.selectById(1L)).thenReturn(user);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        new JwtAuthenticationFilter(jwtUtil, userMapper).doFilter(request, new MockHttpServletResponse(), filterChain);

        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(1L, SecurityContextHolder.getContext().getAuthentication().getPrincipal());
    }
}
