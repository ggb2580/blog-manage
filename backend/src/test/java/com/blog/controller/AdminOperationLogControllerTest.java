package com.blog.controller;

import com.blog.entity.OperationLog;
import com.blog.mapper.LoginLogMapper;
import com.blog.mapper.OperationLogMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminOperationLogControllerTest {

    @Mock
    private OperationLogMapper operationLogMapper;
    @Mock
    private LoginLogMapper loginLogMapper;
    @InjectMocks
    private AdminOperationLogController controller;

    @Test
    void usesDatabaseLevelPagination() {
        OperationLog entry = new OperationLog();
        entry.setAction("POST /api/auth/login");
        when(operationLogMapper.selectCount(any())).thenReturn(5L);
        when(loginLogMapper.selectCount(any())).thenReturn(3L);
        when(operationLogMapper.selectCombinedLogsFiltered(20, 10, null)).thenReturn(List.of(entry));

        var page = controller.list(3, 10).getData();

        assertEquals(8L, page.getTotal());
        assertEquals(1, page.getRecords().size());
        verify(operationLogMapper, never()).selectList(any());
        verify(loginLogMapper, never()).selectList(any());
        verify(operationLogMapper).selectCombinedLogsFiltered(20, 10, null);
    }

    @Test
    void keywordSearchUsesCombinedCountAndFilteredQuery() {
        when(operationLogMapper.countCombinedLogs("登录")).thenReturn(2L);
        when(operationLogMapper.selectCombinedLogsFiltered(0, 20, "登录")).thenReturn(List.of());

        var page = controller.list(1, 20, "  登录  ").getData();

        assertEquals(2L, page.getTotal());
        verify(operationLogMapper).countCombinedLogs("登录");
        verify(operationLogMapper).selectCombinedLogsFiltered(0, 20, "登录");
    }

    @Test
    void exportProducesUtf8BomCsvWithEscapedFields() {
        OperationLog log = new OperationLog();
        log.setUsername("admin");
        log.setAction("DELETE /api/admin/articles/1");
        log.setTarget("=cmd|calc");
        log.setIpAddress("127.0.0.1");
        log.setStatus(200);
        when(operationLogMapper.selectCombinedLogsFiltered(0, 5000, null)).thenReturn(List.of(log));

        var resp = controller.export(null);
        String body = new String(resp.getBody(), java.nio.charset.StandardCharsets.UTF_8);

        assertTrue(resp.getStatusCode().is2xxSuccessful());
        assertTrue(body.startsWith("\uFEFF"));
        assertTrue(body.contains("'=cmd|calc"));
        assertTrue(resp.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION).contains("operation-logs.csv"));
    }

    @Test
    void parseOnlyFailedRecognizesStatusFilters() {
        assertNull(AdminOperationLogController.parseOnlyFailed(null));
        assertNull(AdminOperationLogController.parseOnlyFailed(""));
        assertNull(AdminOperationLogController.parseOnlyFailed("all"));
        assertEquals(Boolean.TRUE, AdminOperationLogController.parseOnlyFailed("failed"));
        assertEquals(Boolean.FALSE, AdminOperationLogController.parseOnlyFailed("success"));
    }

    @Test
    void statusFilterUsesDedicatedCombinedQueryForListAndExport() {
        OperationLog failed = new OperationLog();
        failed.setStatus(401);
        when(operationLogMapper.countCombinedLogsByStatus("admin", Boolean.TRUE)).thenReturn(1L);
        when(operationLogMapper.selectCombinedLogsByStatus(0, 20, "admin", Boolean.TRUE)).thenReturn(List.of(failed));
        when(operationLogMapper.selectCombinedLogsByStatus(0, 5000, "admin", Boolean.TRUE)).thenReturn(List.of(failed));

        var page = controller.list(1, 20, " admin ", "failed").getData();
        assertEquals(1L, page.getTotal());
        assertEquals(401, page.getRecords().get(0).getStatus());
        verify(operationLogMapper, never()).countCombinedLogs(anyString());
        verify(operationLogMapper, never()).selectCombinedLogsFiltered(anyLong(), anyInt(), any());

        var resp = controller.export("admin", "failed");
        assertTrue(new String(resp.getBody(), java.nio.charset.StandardCharsets.UTF_8).contains("401"));
    }


    @Test
    void invalidStatusFilterIsRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> controller.list(1, 20, null, "bad"));
        assertTrue(ex.getMessage().contains("success"));
        assertThrows(IllegalArgumentException.class, () -> controller.export(null, "bad"));
        verifyNoInteractions(operationLogMapper, loginLogMapper);
    }
}
