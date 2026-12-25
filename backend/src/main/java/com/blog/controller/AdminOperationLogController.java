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

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/operation-logs")
public class AdminOperationLogController {

    private final OperationLogMapper operationLogMapper;
    private final LoginLogMapper loginLogMapper;

    @GetMapping
    public Result<Page<OperationLog>> list(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        long total = operationLogMapper.selectCount(new LambdaQueryWrapper<>())
                + loginLogMapper.selectCount(new LambdaQueryWrapper<LoginLog>());
        Page<OperationLog> result = new Page<>(safePage, safeSize, total);
        result.setRecords(operationLogMapper.selectCombinedLogs((safePage - 1L) * safeSize, safeSize));
        return Result.success(result);
    }
}
