package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.Result;
import com.blog.entity.LoginLog;
import com.blog.entity.VisitLog;
import com.blog.mapper.LoginLogMapper;
import com.blog.mapper.VisitLogMapper;
import com.blog.service.VisitLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/access")
@RequiredArgsConstructor
public class AdminAccessController {

    private final LoginLogMapper loginLogMapper;
    private final VisitLogMapper visitLogMapper;
    private final VisitLogService visitLogService;

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalVisits", visitLogService.getTotalVisits());
        stats.put("todayVisits", visitLogService.getTodayVisits());
        stats.put("totalLogins", loginLogMapper.selectCount(new LambdaQueryWrapper<>()));
        stats.put("failedLogins", loginLogMapper.selectCount(
                new LambdaQueryWrapper<LoginLog>().eq(LoginLog::getSuccess, false)));
        return Result.success(stats);
    }

    @GetMapping("/login-logs")
    public Result<Page<LoginLog>> loginLogs(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        Page<LoginLog> p = loginLogMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<LoginLog>().orderByDesc(LoginLog::getCreatedAt)
        );
        return Result.success(p);
    }

    @GetMapping("/visit-logs")
    public Result<Page<VisitLog>> visitLogs(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        Page<VisitLog> p = visitLogMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<VisitLog>().orderByDesc(VisitLog::getCreatedAt)
        );
        return Result.success(p);
    }
}
