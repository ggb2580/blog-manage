package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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

    @GetMapping("/search")
    public Result<Page<OperationLog>> list(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size,
                                           @RequestParam(required = false) String keyword) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = keyword == null ? null : keyword.trim();
        if (kw != null && kw.isEmpty()) kw = null;
        long total = kw == null
                ? operationLogMapper.selectCount(new LambdaQueryWrapper<>()) + loginLogMapper.selectCount(new LambdaQueryWrapper<LoginLog>())
                : operationLogMapper.countCombinedLogs(kw);
        Page<OperationLog> result = new Page<>(safePage, safeSize, total);
        result.setRecords(operationLogMapper.selectCombinedLogsFiltered((safePage - 1L) * safeSize, safeSize, kw));
        return Result.success(result);
    }

    /** 导出操作/登录合并日志为 UTF-8 BOM CSV，支持关键词过滤 */
    @GetMapping(value = "/export", produces = "text/csv; charset=UTF-8")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String keyword) {
        String kw = keyword == null ? null : keyword.trim();
        if (kw != null && kw.isEmpty()) kw = null;
        java.util.List<OperationLog> logs = operationLogMapper.selectCombinedLogsFiltered(0, 5000, kw);
        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append("时间,用户名,操作,目标,IP,状态码\n");
        for (OperationLog l : logs) {
            csv.append(AdminAccessController.escapeCsv(String.valueOf(l.getCreatedAt()))).append(',')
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
