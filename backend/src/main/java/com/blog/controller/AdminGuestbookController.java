package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.AdminStatus;
import com.blog.common.BatchIds;
import com.blog.common.PageParams;
import com.blog.common.Result;
import com.blog.dto.BatchGuestbookRequest;
import com.blog.entity.GuestbookMessage;
import com.blog.mapper.GuestbookMessageMapper;
import com.blog.service.SensitiveWordService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/guestbook")
public class AdminGuestbookController {

    private final GuestbookMessageMapper guestbookMapper;
    private final SensitiveWordService sensitiveWordService;

    @GetMapping
    public Result<Page<GuestbookMessage>> list(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(required = false) String status,
                                               @RequestParam(required = false) String keyword) {
        int safePage = PageParams.page(page);
        int safeSize = PageParams.size(size);
        String safeStatus = AdminStatus.validateReview(status);
        String kw = keyword == null ? null : keyword.trim();
        return Result.success(guestbookMapper.selectPage(
                new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<GuestbookMessage>()
                        .eq(safeStatus != null, GuestbookMessage::getStatus, safeStatus)
                        .and(kw != null && !kw.isEmpty(), w -> w.like(GuestbookMessage::getAuthorName, kw)
                                .or().like(GuestbookMessage::getContent, kw))
                        .orderByDesc(GuestbookMessage::getCreatedAt)
        ));
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam String status) {
        if (!"approved".equals(status) && !"rejected".equals(status) && !"pending".equals(status)) {
            return Result.error(400, "无效的状态");
        }
        GuestbookMessage message = guestbookMapper.selectById(id);
        if (message == null) return Result.error(404, "留言不存在");
        message.setStatus(status);
        guestbookMapper.updateById(message);
        return Result.success();
    }

    /** 管理员回复留言（前台展示），空内容表示清除回复 */
    @PutMapping("/{id}/reply")
    public Result<GuestbookMessage> reply(@PathVariable Long id, @RequestBody Map<String, String> body) {
        GuestbookMessage message = guestbookMapper.selectById(id);
        if (message == null) return Result.error(404, "留言不存在");
        String content = body == null || body.get("content") == null ? "" : body.get("content").trim();
        if (content.length() > 500) return Result.error(400, "回复内容不能超过 500 字");
        if (content.isEmpty()) {
            message.setReplyContent(null);
            message.setRepliedAt(null);
        } else {
            sensitiveWordService.check(content);
            message.setReplyContent(content);
            message.setRepliedAt(LocalDateTime.now());
        }
        guestbookMapper.updateById(message);
        return Result.success(message);
    }

    /** 批量审核或删除留言 */
    @PostMapping("/batch")
    public Result<Void> batch(@RequestBody BatchGuestbookRequest request) {
        List<Long> ids;
        try {
            ids = BatchIds.normalize(request == null ? null : request.getIds(), "留言");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
        String action = request.getAction();
        if (!"approve".equals(action) && !"reject".equals(action) && !"delete".equals(action)) {
            return Result.error(400, "无效的操作");
        }
        if ("delete".equals(action)) {
            guestbookMapper.deleteBatchIds(ids);
            return Result.success();
        }
        String status = "approve".equals(action) ? "approved" : "rejected";
        for (GuestbookMessage message : guestbookMapper.selectBatchIds(ids)) {
            message.setStatus(status);
            guestbookMapper.updateById(message);
        }
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (guestbookMapper.selectById(id) == null) return Result.error(404, "留言不存在");
        guestbookMapper.deleteById(id);
        return Result.success();
    }
}
