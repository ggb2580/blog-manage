package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.Result;
import com.blog.entity.GuestbookMessage;
import com.blog.mapper.GuestbookMessageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/guestbook")
public class AdminGuestbookController {

    private final GuestbookMessageMapper guestbookMapper;

    @GetMapping
    public Result<Page<GuestbookMessage>> list(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(required = false) String status) {
        return Result.success(guestbookMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<GuestbookMessage>()
                        .eq(status != null && !status.isEmpty(), GuestbookMessage::getStatus, status)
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

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        guestbookMapper.deleteById(id);
        return Result.success();
    }
}
