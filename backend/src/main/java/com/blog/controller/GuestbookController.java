package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.common.Result;
import com.blog.dto.GuestbookCreateRequest;
import com.blog.dto.GuestbookResponse;
import com.blog.entity.GuestbookMessage;
import com.blog.mapper.GuestbookMessageMapper;
import com.blog.service.MailService;
import com.blog.service.RateLimitService;
import com.blog.service.SensitiveWordService;
import com.blog.utils.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/guestbook")
public class GuestbookController {

    private final GuestbookMessageMapper guestbookMapper;
    private final RateLimitService rateLimitService;
    private final MailService mailService;
    private final SensitiveWordService sensitiveWordService;

    @GetMapping
    public Result<List<GuestbookResponse>> list() {
        List<GuestbookMessage> messages = guestbookMapper.selectList(
                new LambdaQueryWrapper<GuestbookMessage>()
                        .eq(GuestbookMessage::getStatus, "approved")
                        .orderByDesc(GuestbookMessage::getCreatedAt)
                        .last("LIMIT 200")
        );
        return Result.success(messages.stream().map(m -> {
            GuestbookResponse dto = new GuestbookResponse();
            dto.setId(m.getId());
            dto.setAuthorName(m.getAuthorName());
            dto.setContent(m.getContent());
            dto.setCreatedAt(m.getCreatedAt());
            dto.setReplyContent(m.getReplyContent());
            dto.setRepliedAt(m.getRepliedAt());
            return dto;
        }).toList());
    }

    @PostMapping
    public Result<Void> create(@Valid @RequestBody GuestbookCreateRequest request,
                               HttpServletRequest servletRequest) {
        String ip = IpUtils.getClientIp(servletRequest);
        // 先做内容合规校验再计限流次数，被敏感词拦截的留言不应消耗用户的留言配额
        sensitiveWordService.check(request.getContent());
        rateLimitService.check("guestbook:rate:min:", ip, 1, 60, "留言太频繁，请稍后再试");
        rateLimitService.check("guestbook:rate:hour:", ip, 10, 3600, "留言次数过多，请一小时后再试");

        GuestbookMessage message = new GuestbookMessage();
        message.setAuthorName(request.getAuthorName().trim());
        message.setAuthorEmail(request.getAuthorEmail() == null || request.getAuthorEmail().isBlank()
                ? null : request.getAuthorEmail().trim());
        message.setContent(request.getContent().trim());
        message.setStatus("pending");
        message.setIpAddress(ip);
        guestbookMapper.insert(message);

        mailService.notifyAdmin("博客有新留言待审核",
                message.getAuthorName() + "：" + message.getContent() + "\n\n请到后台「留言板」审核。");
        return Result.success();
    }
}
