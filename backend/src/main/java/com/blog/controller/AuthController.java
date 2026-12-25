package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.common.Result;
import com.blog.dto.LoginRequest;
import com.blog.dto.LoginResponse;
import com.blog.dto.PasswordChangeRequest;
import com.blog.dto.ProfileRequest;
import com.blog.dto.UserProfileResponse;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String LOGIN_FAIL_PREFIX = "login:fail:";
    private static final String LOGIN_LOCK_PREFIX = "login:lock:";
    private static final String LOGIN_USER_FAIL_PREFIX = "login:fail:user:";
    private static final String LOGIN_USER_LOCK_PREFIX = "login:lock:user:";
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
        String username = request.getUsername() == null ? "" : request.getUsername().trim();
        String lockKey = LOGIN_LOCK_PREFIX + ip;
        String userLockKey = LOGIN_USER_LOCK_PREFIX + username;

        // 暴力破解防护：同一 IP 或同一账号连续失败达到阈值后临时锁定
        try {
            if (redisTemplate.opsForValue().get(lockKey) != null
                    || redisTemplate.opsForValue().get(userLockKey) != null) {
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

            recordFailure(username, ip);
            return Result.error(401, "用户名或密码错误");
        }

        // 登录成功，清除该 IP 与该账号的失败计数
        clearFailure(username, ip);

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(),
                JwtUtil.tokenVersion(user.getPasswordHash()));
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

    @GetMapping("/profile")
    public Result<UserProfileResponse> profile(@AuthenticationPrincipal Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) return Result.error(404, "用户不存在");
        UserProfileResponse resp = new UserProfileResponse();
        resp.setId(user.getId());
        resp.setUsername(user.getUsername());
        resp.setNickname(user.getNickname());
        resp.setAvatar(user.getAvatar());
        resp.setBio(user.getBio());
        resp.setRole(user.getRole());
        return Result.success(resp);
    }

    @PutMapping("/profile")
    public Result<UserProfileResponse> updateProfile(@AuthenticationPrincipal Long userId,
                                                      @Valid @RequestBody ProfileRequest request) {
        User user = userMapper.selectById(userId);
        if (user == null) return Result.error(404, "用户不存在");
        user.setNickname(request.getNickname());
        user.setAvatar(request.getAvatar());
        user.setBio(request.getBio());
        userMapper.updateById(user);
        return profile(userId);
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@AuthenticationPrincipal Long userId,
                                       @Valid @RequestBody PasswordChangeRequest request) {
        User user = userMapper.selectById(userId);
        if (user == null) return Result.error(404, "用户不存在");
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            return Result.error(400, "原密码不正确");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            return Result.error(400, "新密码不能与原密码相同");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(user);
        return Result.success();
    }

    private void recordFailure(String username, String ip) {
        try {
            recordFailureForKey(LOGIN_FAIL_PREFIX + ip, lockKeyFor(ip));
            if (!username.isEmpty()) {
                recordFailureForKey(LOGIN_USER_FAIL_PREFIX + username, LOGIN_USER_LOCK_PREFIX + username);
            }
        } catch (Exception ignore) {
            // Redis 不可用时跳过限流
        }
    }

    private void recordFailureForKey(String failKey, String lockKey) {
        Object val = redisTemplate.opsForValue().get(failKey);
        int attempts = val instanceof Number ? ((Number) val).intValue() : 0;
        attempts++;
        if (attempts >= MAX_FAIL_ATTEMPTS) {
            redisTemplate.opsForValue().set(lockKey, "1", LOCK_MINUTES, TimeUnit.MINUTES);
            redisTemplate.delete(failKey);
        } else {
            redisTemplate.opsForValue().set(failKey, attempts, LOCK_MINUTES, TimeUnit.MINUTES);
        }
    }

    private void clearFailure(String username, String ip) {
        try {
            redisTemplate.delete(LOGIN_FAIL_PREFIX + ip);
            redisTemplate.delete(lockKeyFor(ip));
            if (!username.isEmpty()) {
                redisTemplate.delete(LOGIN_USER_FAIL_PREFIX + username);
                redisTemplate.delete(LOGIN_USER_LOCK_PREFIX + username);
            }
        } catch (Exception ignore) {
            // Redis 不可用时跳过
        }
    }

    private String lockKeyFor(String ip) {
        return LOGIN_LOCK_PREFIX + ip;
    }
}
