package com.blog.controller;

import com.blog.entity.OperationLog;
import com.blog.mapper.LoginLogMapper;
import com.blog.mapper.OperationLogMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
        when(operationLogMapper.selectCombinedLogs(20, 10)).thenReturn(List.of(entry));

        var page = controller.list(3, 10).getData();

        assertEquals(8L, page.getTotal());
        assertEquals(1, page.getRecords().size());
        verify(operationLogMapper, never()).selectList(any());
        verify(loginLogMapper, never()).selectList(any());
        verify(operationLogMapper).selectCombinedLogs(20, 10);
    }
}
