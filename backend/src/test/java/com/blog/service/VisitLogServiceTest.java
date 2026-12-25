package com.blog.service;

import com.blog.entity.VisitLog;
import com.blog.mapper.VisitLogMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class VisitLogServiceTest {

    @Mock
    private VisitLogMapper visitLogMapper;

    @InjectMocks
    private VisitLogService visitLogService;

    @Test
    void logVisitTruncatesOversizedHeaders() {
        String longUa = "M".repeat(1200);
        String longReferer = "https://example.com/" + "a".repeat(900);
        visitLogService.logVisit("/posts/test", 1L, "127.0.0.1", longUa, longReferer);

        ArgumentCaptor<VisitLog> captor = ArgumentCaptor.forClass(VisitLog.class);
        verify(visitLogMapper).insert(captor.capture());
        VisitLog saved = captor.getValue();
        assertEquals(500, saved.getUserAgent().length());
        assertEquals(500, saved.getReferer().length());
        assertEquals("127.0.0.1", saved.getIpAddress());
    }

    @Test
    void logVisitKeepsNormalValues() {
        visitLogService.logVisit("/posts/test", 1L, "127.0.0.1", "Chrome", "https://example.com");
        ArgumentCaptor<VisitLog> captor = ArgumentCaptor.forClass(VisitLog.class);
        verify(visitLogMapper).insert(captor.capture());
        assertEquals("Chrome", captor.getValue().getUserAgent());
        assertEquals("https://example.com", captor.getValue().getReferer());
    }
}
