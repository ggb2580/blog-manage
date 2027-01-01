package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.AdminStatus;
import com.blog.common.BatchIds;
import com.blog.common.PageParams;
import com.blog.common.Result;
import com.blog.dto.BatchFriendLinkRequest;
import com.blog.dto.FriendLinkApplyRequest;
import com.blog.entity.FriendLink;
import com.blog.mapper.FriendLinkMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/friend-links")
public class AdminFriendLinkController {

    private final FriendLinkMapper friendLinkMapper;

    @GetMapping
    public Result<Page<FriendLink>> list(@RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "20") int size,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(required = false) String keyword) {
        int safePage = PageParams.page(page);
        int safeSize = PageParams.size(size);
        String safeStatus = AdminStatus.validateReview(status);
        String kw = keyword == null ? null : keyword.trim();
        return Result.success(friendLinkMapper.selectPage(
                new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<FriendLink>()
                        .eq(safeStatus != null, FriendLink::getStatus, safeStatus)
                        .and(kw != null && !kw.isEmpty(), w -> w.like(FriendLink::getName, kw)
                                .or().like(FriendLink::getUrl, kw)
                                .or().like(FriendLink::getDescription, kw))
                        .orderByDesc(FriendLink::getCreatedAt)
        ));
    }

    @PostMapping
    public Result<FriendLink> create(@Valid @RequestBody FriendLinkApplyRequest request) {
        FriendLink link = new FriendLink();
        link.setName(request.getName().trim());
        link.setUrl(request.getUrl().trim());
        link.setDescription(request.getDescription() == null ? null : request.getDescription().trim());
        link.setStatus("approved");
        friendLinkMapper.insert(link);
        return Result.success(link);
    }

    /** 编辑友链基础信息（复用申请 DTO 的 http/https URL 安全校验） */
    @PutMapping("/{id}")
    public Result<FriendLink> update(@PathVariable Long id, @Valid @RequestBody FriendLinkApplyRequest request) {
        FriendLink link = friendLinkMapper.selectById(id);
        if (link == null) return Result.error(404, "友链不存在");
        link.setName(request.getName().trim());
        link.setUrl(request.getUrl().trim());
        link.setDescription(request.getDescription() == null ? null : request.getDescription().trim());
        friendLinkMapper.updateById(link);
        return Result.success(link);
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam String status) {
        if (!"approved".equals(status) && !"rejected".equals(status) && !"pending".equals(status)) {
            return Result.error(400, "无效的状态");
        }
        FriendLink link = friendLinkMapper.selectById(id);
        if (link == null) return Result.error(404, "友链不存在");
        link.setStatus(status);
        friendLinkMapper.updateById(link);
        return Result.success();
    }

    /** 批量审核或删除友链 */
    @PostMapping("/batch")
    public Result<Void> batch(@RequestBody BatchFriendLinkRequest request) {
        List<Long> ids;
        try {
            ids = BatchIds.normalize(request == null ? null : request.getIds(), "友链");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
        String action = request.getAction();
        if (!"approve".equals(action) && !"reject".equals(action) && !"delete".equals(action)) {
            return Result.error(400, "无效的操作");
        }
        if ("delete".equals(action)) {
            friendLinkMapper.deleteBatchIds(ids);
            return Result.success();
        }
        String status = "approve".equals(action) ? "approved" : "rejected";
        for (FriendLink link : friendLinkMapper.selectBatchIds(ids)) {
            link.setStatus(status);
            friendLinkMapper.updateById(link);
        }
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (friendLinkMapper.selectById(id) == null) return Result.error(404, "友链不存在");
        friendLinkMapper.deleteById(id);
        return Result.success();
    }
}
