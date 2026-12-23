package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.Result;
import com.blog.entity.LoginLog;
import com.blog.entity.OperationLog;
import com.blog.mapper.LoginLogMapper;
import com.blog.mapper.OperationLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/operation-logs")
public class AdminOperationLogController {

    private final OperationLogMapper operationLogMapper;
    private final LoginLogMapper loginLogMapper;

    @GetMapping
    public Result<Page<OperationLog>> list(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        List<OperationLog> all = new ArrayList<>();
        operationLogMapper.selectList(
                new LambdaQueryWrapper<OperationLog>().orderByDesc(OperationLog::getCreatedAt)
        ).forEach(all::add);

        // 登录记录也是后台安全审计的一部分，与写操作日志合并展示
        loginLogMapper.selectList(
                new LambdaQueryWrapper<LoginLog>().orderByDesc(LoginLog::getCreatedAt)
        ).forEach(log -> {
            OperationLog entry = new OperationLog();
            entry.setUsername(log.getUsername());
            entry.setAction("POST /api/auth/login");
            boolean success = Boolean.TRUE.equals(log.getSuccess());
            entry.setTarget(success ? "登录成功"
                    : "登录失败" + (log.getFailReason() != null ? "：" + log.getFailReason() : ""));
            entry.setIpAddress(log.getIpAddress());
            entry.setStatus(success ? 200 : 401);
            entry.setCreatedAt(log.getCreatedAt());
            all.add(entry);
        });

        all.sort(Comparator.comparing(OperationLog::getCreatedAt,
                Comparator.nullsLast(Comparator.reverseOrder())));

        int total = all.size();
        int from = Math.min(Math.max(page - 1, 0) * size, total);
        int to = Math.min(from + size, total);
        Page<OperationLog> result = new Page<>(page, size, total);
        result.setRecords(all.subList(from, to));
        return Result.success(result);
    }
}
