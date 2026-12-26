package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.common.Result;
import com.blog.dto.FriendLinkApplyRequest;
import com.blog.entity.FriendLink;
import com.blog.mapper.FriendLinkMapper;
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
@RequestMapping("/api/friend-links")
public class FriendLinkController {

    private final FriendLinkMapper friendLinkMapper;
    private final RateLimitService rateLimitService;
    private final MailService mailService;
    private final SensitiveWordService sensitiveWordService;

    @GetMapping
    public Result<List<FriendLink>> list() {
        return Result.success(friendLinkMapper.selectList(
                new LambdaQueryWrapper<FriendLink>()
                        .eq(FriendLink::getStatus, "approved")
                        .orderByAsc(FriendLink::getId)
        ));
    }

    @PostMapping
    public Result<Void> apply(@Valid @RequestBody FriendLinkApplyRequest request,
                              HttpServletRequest servletRequest) {
        String ip = IpUtils.getClientIp(servletRequest);
        rateLimitService.check("friendlink:rate:hour:", ip, 3, 3600, "友链申请太频繁，请稍后再试");
        String trimmedName = request.getName().trim();
        String trimmedDesc = request.getDescription() == null ? null : request.getDescription().trim();
        sensitiveWordService.check(trimmedName);
        if (trimmedDesc != null) sensitiveWordService.check(trimmedDesc);

        String normalizedUrl = request.getUrl().trim();
        Long existing = friendLinkMapper.selectCount(
                new LambdaQueryWrapper<FriendLink>().eq(FriendLink::getUrl, normalizedUrl));
        if (existing != null && existing > 0) {
            return Result.error(400, "该网站已提交过友链申请，请勿重复提交");
        }

        FriendLink link = new FriendLink();
        link.setName(trimmedName);
        link.setUrl(normalizedUrl);
        link.setDescription(trimmedDesc);
        link.setStatus("pending");
        friendLinkMapper.insert(link);

        mailService.notifyAdmin("博客收到友链申请",
                link.getName() + " (" + link.getUrl() + ")\n" + (link.getDescription() == null ? "" : link.getDescription())
                        + "\n\n请到后台「友链管理」审核。");
        return Result.success();
    }
}
