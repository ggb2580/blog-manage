package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.PageParams;
import com.blog.common.Result;
import com.blog.entity.LoginLog;
import com.blog.entity.OperationLog;
import com.blog.mapper.LoginLogMapper;
import com.blog.mapper.OperationLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/operation-logs")
public class AdminOperationLogController {

    private final OperationLogMapper operationLogMapper;
    private final LoginLogMapper loginLogMapper;

    @GetMapping
    public Result<Page<OperationLog>> list(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return list(page, size, null);
    }

    public Result<Page<OperationLog>> list(int page, int size, String keyword) {
        return list(page, size, keyword, null);
    }

    /** 解析状态筛选：success = 状态码 < 400，failed = 状态码 >= 400 */
    public static Boolean parseOnlyFailed(String status) {
        if ("failed".equalsIgnoreCase(status)) return Boolean.TRUE;
        if ("success".equalsIgnoreCase(status)) return Boolean.FALSE;
        return null;
    }

    private static Boolean validateStatus(String status) {
        if (status != null && !status.isEmpty() && parseOnlyFailed(status) == null) {
            throw new IllegalArgumentException("无效的状态筛选：仅支持 success 或 failed");
        }
        return parseOnlyFailed(status);
    }

    @GetMapping("/search")
    public Result<Page<OperationLog>> list(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) String status) {
        int safePage = PageParams.page(page);
        int safeSize = PageParams.size(size);
        String kw = keyword == null ? null : keyword.trim();
        if (kw != null && kw.isEmpty()) kw = null;
        Boolean onlyFailed = validateStatus(status);
        long total;
        if (onlyFailed == null) {
            total = kw == null
                    ? operationLogMapper.selectCount(new LambdaQueryWrapper<>()) + loginLogMapper.selectCount(new LambdaQueryWrapper<LoginLog>())
                    : operationLogMapper.countCombinedLogs(kw);
        } else {
            total = operationLogMapper.countCombinedLogsByStatus(kw, onlyFailed);
        }
        Page<OperationLog> result = new Page<>(safePage, safeSize, total);
        result.setRecords(onlyFailed == null
                ? operationLogMapper.selectCombinedLogsFiltered((safePage - 1L) * safeSize, safeSize, kw)
                : operationLogMapper.selectCombinedLogsByStatus((safePage - 1L) * safeSize, safeSize, kw, onlyFailed));
        return Result.success(result);
    }

    /** 导出操作/登录合并日志为 UTF-8 BOM CSV，支持关键词与状态过滤 */
    public ResponseEntity<byte[]> export(String keyword) {
        return export(keyword, null);
    }

    @GetMapping(value = "/export", produces = "text/csv; charset=UTF-8")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) String status) {
        String kw = keyword == null ? null : keyword.trim();
        if (kw != null && kw.isEmpty()) kw = null;
        Boolean onlyFailed = validateStatus(status);
        java.util.List<OperationLog> logs = onlyFailed == null
                ? operationLogMapper.selectCombinedLogsFiltered(0, 5000, kw)
                : operationLogMapper.selectCombinedLogsByStatus(0, 5000, kw, onlyFailed);
        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append("时间,用户名,操作,目标,IP,状态码\n");
        for (OperationLog l : logs) {
            csv.append(AdminAccessController.escapeCsv(l.getCreatedAt() == null ? "" : l.getCreatedAt().toString())).append(',')
                    .append(AdminAccessController.escapeCsv(l.getUsername())).append(',')
                    .append(AdminAccessController.escapeCsv(l.getAction())).append(',')
                    .append(AdminAccessController.escapeCsv(l.getTarget())).append(',')
                    .append(AdminAccessController.escapeCsv(l.getIpAddress())).append(',')
                    .append(AdminAccessController.escapeCsv(l.getStatus() == null ? "" : l.getStatus().toString())).append('\n');
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"operation-logs.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }
}
