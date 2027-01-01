package com.blog.controller;

import com.blog.common.Result;
import com.blog.dto.BatchGuestbookRequest;
import com.blog.entity.GuestbookMessage;
import com.blog.mapper.GuestbookMessageMapper;
import com.blog.service.SensitiveWordService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminGuestbookControllerTest {

    @Mock
    private GuestbookMessageMapper guestbookMapper;
    @Mock
    private SensitiveWordService sensitiveWordService;

    @Test
    void replyRejectsMissingMessageAndTooLongContent() {
        AdminGuestbookController controller = new AdminGuestbookController(guestbookMapper, sensitiveWordService);
        when(guestbookMapper.selectById(1L)).thenReturn(null);
        assertEquals(404, controller.reply(1L, Map.of("content", "hi")).getCode());

        GuestbookMessage msg = new GuestbookMessage();
        msg.setId(2L);
        when(guestbookMapper.selectById(2L)).thenReturn(msg);
        assertEquals(400, controller.reply(2L, Map.of("content", "a".repeat(501))).getCode());
        verify(guestbookMapper, never()).updateById(any(GuestbookMessage.class));
    }

    @Test
    void replyTrimsContentAndSetsRepliedAt() {
        AdminGuestbookController controller = new AdminGuestbookController(guestbookMapper, sensitiveWordService);
        GuestbookMessage msg = new GuestbookMessage();
        msg.setId(3L);
        when(guestbookMapper.selectById(3L)).thenReturn(msg);

        Result<GuestbookMessage> result = controller.reply(3L, Map.of("content", "  感谢留言  "));

        assertEquals(200, result.getCode());
        assertEquals("感谢留言", msg.getReplyContent());
        assertNotNull(msg.getRepliedAt());
        verify(sensitiveWordService).check("感谢留言");
        verify(guestbookMapper).updateById(msg);
    }

    @Test
    void emptyReplyClearsExistingReply() {
        AdminGuestbookController controller = new AdminGuestbookController(guestbookMapper, sensitiveWordService);
        GuestbookMessage msg = new GuestbookMessage();
        msg.setId(4L);
        msg.setReplyContent("旧回复");
        when(guestbookMapper.selectById(4L)).thenReturn(msg);

        controller.reply(4L, Map.of("content", "   "));

        assertNull(msg.getReplyContent());
        assertNull(msg.getRepliedAt());
        verify(sensitiveWordService, never()).check(any());
    }

    private BatchGuestbookRequest batch(java.util.List<Long> ids, String action) {
        BatchGuestbookRequest r = new BatchGuestbookRequest();
        r.setIds(ids);
        r.setAction(action);
        return r;
    }

    @Test
    void batchValidatesIdsAndAction() {
        AdminGuestbookController controller = new AdminGuestbookController(guestbookMapper, sensitiveWordService);
        assertEquals(400, controller.batch(batch(java.util.List.of(), "approve")).getCode());
        assertEquals(400, controller.batch(batch(java.util.List.of(1L), "unknown")).getCode());
        java.util.List<Long> tooMany = new java.util.ArrayList<>();
        for (long i = 1; i <= 101; i++) tooMany.add(i);
        assertEquals(400, controller.batch(batch(tooMany, "approve")).getCode());
        verify(guestbookMapper, never()).updateById(any(GuestbookMessage.class));
    }

    @Test
    void batchApproveUpdatesStatusOfEachMessage() {
        AdminGuestbookController controller = new AdminGuestbookController(guestbookMapper, sensitiveWordService);
        GuestbookMessage a = new GuestbookMessage(); a.setId(1L); a.setStatus("pending");
        GuestbookMessage b = new GuestbookMessage(); b.setId(2L); b.setStatus("rejected");
        when(guestbookMapper.selectBatchIds(java.util.List.of(1L, 2L))).thenReturn(java.util.List.of(a, b));

        assertEquals(200, controller.batch(batch(java.util.List.of(1L, 2L), "approve")).getCode());
        assertEquals("approved", a.getStatus());
        assertEquals("approved", b.getStatus());
        verify(guestbookMapper, times(2)).updateById(any(GuestbookMessage.class));
    }

    @Test
    void batchIgnoresNullAndDuplicateIds() {
        AdminGuestbookController controller = new AdminGuestbookController(guestbookMapper, sensitiveWordService);
        assertEquals(200, controller.batch(batch(java.util.Arrays.asList(3L, null, 3L, 4L), "delete")).getCode());
        verify(guestbookMapper).deleteBatchIds(java.util.List.of(3L, 4L));
    }

    @Test
    void deleteReturns404WhenMessageDoesNotExist() {
        AdminGuestbookController controller = new AdminGuestbookController(guestbookMapper, sensitiveWordService);
        when(guestbookMapper.selectById(99L)).thenReturn(null);
        assertEquals(404, controller.delete(99L).getCode());
        verify(guestbookMapper, never()).deleteById(any(GuestbookMessage.class));
    }

    @Test
    void listRejectsInvalidStatusFilter() {
        AdminGuestbookController controller = new AdminGuestbookController(guestbookMapper, sensitiveWordService);
        assertThrows(IllegalArgumentException.class, () -> controller.list(1, 20, "unknown", null));
    }

    @Test
    void batchDeleteUsesBatchMapperCall() {
        AdminGuestbookController controller = new AdminGuestbookController(guestbookMapper, sensitiveWordService);
        assertEquals(200, controller.batch(batch(java.util.List.of(3L, 4L), "delete")).getCode());
        verify(guestbookMapper).deleteBatchIds(java.util.List.of(3L, 4L));
    }
}
