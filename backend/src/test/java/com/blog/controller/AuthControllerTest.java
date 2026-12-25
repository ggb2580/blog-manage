package com.blog.controller;

import com.blog.dto.LoginRequest;
import com.blog.mapper.LoginLogMapper;
import com.blog.mapper.UserMapper;
import com.blog.utils.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private LoginLogMapper loginLogMapper;
    @Mock
    private RedisTemplate<String, Object> redisTemplate;
    @Mock
    private ValueOperations<String, Object> valueOperations;

    private AuthController controller;
    private final Map<String, Object> store = new HashMap<>();

    @BeforeEach
    void setUp() {
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.get(anyString())).thenAnswer(inv -> store.get(inv.getArgument(0)));
        lenient().doAnswer(inv -> {
            store.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(valueOperations).set(anyString(), any(), anyLong(), any(TimeUnit.class));
        lenient().when(redisTemplate.delete(anyString()))
                .thenAnswer(inv -> store.remove(inv.getArgument(0)) != null);
        controller = new AuthController(userMapper, jwtUtil, passwordEncoder, loginLogMapper, redisTemplate);
    }

    @Test
    void failedLoginsLockAccountEvenFromDifferentIps() {
        LoginRequest req = new LoginRequest();
        req.setUsername("admin");
        req.setPassword("wrong");
        when(userMapper.selectOne(any())).thenReturn(null);

        for (int i = 0; i < 5; i++) {
            MockHttpServletRequest r1 = new MockHttpServletRequest();
            r1.setRemoteAddr("10.0.0." + i);
            assertEquals(401, controller.login(req, r1).getCode());
        }

        MockHttpServletRequest otherIp = new MockHttpServletRequest();
        otherIp.setRemoteAddr("192.168.1.99");
        var res = controller.login(req, otherIp);
        assertEquals(429, res.getCode());
        assertTrue(store.containsKey("login:lock:user:admin"));
    }
}
