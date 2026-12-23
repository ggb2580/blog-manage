package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.common.Result;
import com.blog.dto.LoginRequest;
import com.blog.dto.LoginResponse;
import com.blog.entity.LoginLog;
import com.blog.entity.User;
import com.blog.mapper.LoginLogMapper;
import com.blog.mapper.UserMapper;
import com.blog.utils.IpUtils;
import com.blog.utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String LOGIN_FAIL_PREFIX = "login:fail:";
    private static final String LOGIN_LOCK_PREFIX = "login:lock:";
    private static final int MAX_FAIL_ATTEMPTS = 5;
    private static final long LOCK_MINUTES = 15;

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final LoginLogMapper loginLogMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                        HttpServletRequest servletRequest) {
        String ip = IpUtils.getClientIp(servletRequest);
        String ua = servletRequest.getHeader("User-Agent");
        String lockKey = LOGIN_LOCK_PREFIX + ip;

        // 暴力破解防护：同一 IP 连续失败达到阈值后临时锁定
        try {
            Object locked = redisTemplate.opsForValue().get(lockKey);
            if (locked != null) {
                return Result.error(429, "登录失败次数过多，请 " + LOCK_MINUTES + " 分钟后再试");
            }
        } catch (Exception ignore) {
            // Redis 不可用时跳过限流，不影响主流程
        }

        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, request.getUsername())
        );

        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            LoginLog log = new LoginLog();
            log.setUsername(request.getUsername());
            log.setIpAddress(ip);
            log.setUserAgent(ua);
            log.setSuccess(false);
            log.setFailReason("用户名或密码错误");
            loginLogMapper.insert(log);

            recordFailure(ip);
            return Result.error(401, "用户名或密码错误");
        }

        // 登录成功，清除该 IP 的失败计数
        clearFailure(ip);

        String token = jwtUtil.generateToken(user.getId(), user.getUsername());
        LoginResponse.UserInfo userInfo = new LoginResponse.UserInfo(
                user.getId(), user.getUsername(), user.getNickname(),
                user.getAvatar(), user.getRole()
        );

        LoginLog log = new LoginLog();
        log.setUsername(user.getUsername());
        log.setIpAddress(ip);
        log.setUserAgent(ua);
        log.setSuccess(true);
        loginLogMapper.insert(log);

        return Result.success(new LoginResponse(token, userInfo));
    }

    private void recordFailure(String ip) {
        try {
            String failKey = LOGIN_FAIL_PREFIX + ip;
            Object val = redisTemplate.opsForValue().get(failKey);
            int attempts = val instanceof Number ? ((Number) val).intValue() : 0;
            attempts++;
            if (attempts >= MAX_FAIL_ATTEMPTS) {
                redisTemplate.opsForValue().set(lockKeyFor(ip), "1", LOCK_MINUTES, TimeUnit.MINUTES);
                redisTemplate.delete(failKey);
            } else {
                redisTemplate.opsForValue().set(failKey, attempts, LOCK_MINUTES, TimeUnit.MINUTES);
            }
        } catch (Exception ignore) {
            // Redis 不可用时跳过限流
        }
    }

    private void clearFailure(String ip) {
        try {
            redisTemplate.delete(LOGIN_FAIL_PREFIX + ip);
            redisTemplate.delete(lockKeyFor(ip));
        } catch (Exception ignore) {
            // Redis 不可用时跳过
        }
    }

    private String lockKeyFor(String ip) {
        return LOGIN_LOCK_PREFIX + ip;
    }
}
