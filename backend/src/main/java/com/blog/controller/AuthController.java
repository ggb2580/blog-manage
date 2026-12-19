package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.common.Result;
import com.blog.dto.LoginRequest;
import com.blog.dto.LoginResponse;
import com.blog.entity.LoginLog;
import com.blog.entity.User;
import com.blog.mapper.LoginLogMapper;
import com.blog.mapper.UserMapper;
import com.blog.utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final LoginLogMapper loginLogMapper;

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                        HttpServletRequest servletRequest) {
        String ip = servletRequest.getRemoteAddr();
        String ua = servletRequest.getHeader("User-Agent");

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
            return Result.error(401, "用户名或密码错误");
        }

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
}
