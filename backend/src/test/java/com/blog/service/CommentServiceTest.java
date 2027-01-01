package com.blog.service;

import com.blog.dto.CommentCreateRequest;
import com.blog.dto.CommentResponse;
import com.blog.entity.Article;
import com.blog.entity.Comment;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.CommentMapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private CommentMapper commentMapper;
    @Mock
    private ArticleMapper articleMapper;
    @Mock
    private RedisTemplate<String, Object> redisTemplate;
    @Mock
    private ValueOperations<String, Object> valueOperations;
    @Mock
    private MailService mailService;
    @Mock
    private SensitiveWordService sensitiveWordService;

    private CommentService service;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Comment.class);
    }

    @Test
    void adminCommentQueryAppliesKeywordAndArticleFilter() {
        Page<Comment> empty = new Page<>();
        when(commentMapper.selectPage(any(Page.class), any())).thenReturn(empty);

        service.getAllComments(1, 20, "pending", "  广告  ", 9L);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaQueryWrapper<Comment>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(commentMapper).selectPage(any(Page.class), captor.capture());
        String sql = captor.getValue().getSqlSegment();
        assertTrue(sql.contains("article_id"));
        assertTrue(sql.contains("LIKE"));
        assertTrue(captor.getValue().getParamNameValuePairs().values().stream()
                .anyMatch(v -> String.valueOf(v).contains("%广告%")));
    }

    @BeforeEach
    void setUp() {
        service = new CommentService(commentMapper, articleMapper, redisTemplate, mailService, sensitiveWordService);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    private CommentCreateRequest request() {
        CommentCreateRequest r = new CommentCreateRequest();
        r.setAuthorName("访客");
        r.setAuthorEmail("guest@example.com");
        r.setContent("写得不错");
        return r;
    }

    private Article publishedArticle() {
        Article a = new Article();
        a.setId(1L);
        a.setStatus("published");
        a.setIsPublic(true);
        return a;
    }

    @Test
    void getApprovedComments_shouldNotExposeEmailOrIp() {
        Comment parent = new Comment();
        parent.setId(10L);
        parent.setArticleId(1L);
        parent.setAuthorName("张三");
        parent.setAuthorEmail("zhang@example.com");
        parent.setIpAddress("1.2.3.4");
        parent.setContent("顶");
        parent.setStatus("approved");
        parent.setCreatedAt(LocalDateTime.of(2026, 12, 23, 10, 0));

        Comment reply = new Comment();
        reply.setId(11L);
        reply.setArticleId(1L);
        reply.setParentId(10L);
        reply.setAuthorName("李四");
        reply.setAuthorEmail("li@example.com");
        reply.setIpAddress("5.6.7.8");
        reply.setContent("同顶");
        reply.setStatus("approved");
        reply.setCreatedAt(LocalDateTime.of(2026, 12, 23, 11, 0));

        when(commentMapper.selectList(any())).thenReturn(List.of(parent, reply));

        List<CommentResponse> result = service.getApprovedComments(1L);
        assertEquals(1, result.size());
        CommentResponse top = result.get(0);
        assertEquals("张三", top.getAuthorName());
        assertEquals(1, top.getReplies().size());
        assertEquals("李四", top.getReplies().get(0).getAuthorName());
        // 反射确认 DTO 根本没有 email/ip 字段
        for (var field : CommentResponse.class.getDeclaredFields()) {
            assertFalse(field.getName().contains("email") || field.getName().contains("ip"),
                    "公开评论 DTO 不应包含隐私字段: " + field.getName());
        }
    }

    @Test
    void create_shouldRejectUnpublishedArticle() {
        Article draft = publishedArticle();
        draft.setStatus("draft");
        when(articleMapper.selectById(1L)).thenReturn(draft);

        assertThrows(IllegalArgumentException.class, () -> service.create(request(), 1L, "1.2.3.4"));
        verifyNoInteractions(commentMapper);
    }

    @Test
    void create_shouldRejectPrivateOrDeletedArticle() {
        Article privateArticle = publishedArticle();
        privateArticle.setIsPublic(false);
        when(articleMapper.selectById(1L)).thenReturn(privateArticle);
        assertThrows(IllegalArgumentException.class, () -> service.create(request(), 1L, "1.2.3.4"));

        Article deleted = publishedArticle();
        deleted.setDeletedAt(LocalDateTime.now());
        when(articleMapper.selectById(1L)).thenReturn(deleted);
        assertThrows(IllegalArgumentException.class, () -> service.create(request(), 1L, "1.2.3.4"));
        verifyNoInteractions(commentMapper);
    }

    @Test
    void getApprovedComments_promotesOrphanRepliesToTopLevel() {
        Comment orphan = new Comment();
        orphan.setId(20L);
        orphan.setArticleId(1L);
        orphan.setParentId(19L); // 父评论已被删除或拒绝
        orphan.setAuthorName("孤儿回复");
        orphan.setContent("仍然可见");
        orphan.setStatus("approved");
        when(commentMapper.selectList(any())).thenReturn(List.of(orphan));

        List<CommentResponse> result = service.getApprovedComments(1L);
        assertEquals(1, result.size());
        assertNull(result.get(0).getParentId());
        assertEquals("孤儿回复", result.get(0).getAuthorName());
    }

    @Test
    void getApprovedComments_flattensNestedRepliesToRootInsteadOfDroppingThem() {
        Comment top = new Comment();
        top.setId(1L); top.setArticleId(1L); top.setAuthorName("顶层"); top.setContent("顶层评论"); top.setStatus("approved");
        Comment reply = new Comment();
        reply.setId(2L); reply.setArticleId(1L); reply.setParentId(1L); reply.setAuthorName("回复者"); reply.setContent("一级回复"); reply.setStatus("approved");
        Comment nested = new Comment();
        nested.setId(3L); nested.setArticleId(1L); nested.setParentId(2L); nested.setAuthorName("追问者"); nested.setContent("回复的回复"); nested.setStatus("approved");
        when(commentMapper.selectList(any())).thenReturn(List.of(top, reply, nested));

        List<CommentResponse> result = service.getApprovedComments(1L);

        assertEquals(1, result.size());
        CommentResponse root = result.get(0);
        assertEquals(1L, root.getId());
        assertEquals(2, root.getReplies().size());
        assertEquals(2L, root.getReplies().get(0).getId());
        assertEquals(3L, root.getReplies().get(1).getId());
        assertEquals(1L, root.getReplies().get(1).getParentId(), "二级回复应扁平挂到顶层评论");
    }

    @Test
    void create_shouldNotConsumeRateLimitWhenSensitiveWordRejected() {
        when(articleMapper.selectById(1L)).thenReturn(publishedArticle());
        doThrow(new IllegalArgumentException("内容包含不允许的词语")).when(sensitiveWordService).check(anyString());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.create(request(), 1L, "1.2.3.4"));
        assertTrue(ex.getMessage().contains("不允许"));

        verify(valueOperations, never()).increment(anyString());
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    @Test
    void create_shouldRejectWhenRateLimited() {
        when(articleMapper.selectById(1L)).thenReturn(publishedArticle());
        when(valueOperations.increment(anyString())).thenReturn(2L);

        assertThrows(IllegalArgumentException.class, () -> service.create(request(), 1L, "1.2.3.4"));
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    @Test
    void approveRejectDeleteThrowNotFoundForMissingComment() {
        assertThrows(com.blog.common.NotFoundException.class, () -> service.approve(99L));
        assertThrows(com.blog.common.NotFoundException.class, () -> service.reject(99L));
        assertThrows(com.blog.common.NotFoundException.class, () -> service.delete(99L));
        verify(commentMapper, never()).deleteById(anyLong());
    }

    @Test
    void batchUpdateShouldValidateInputs() {
        assertThrows(IllegalArgumentException.class, () -> service.batchUpdate(List.of(), "approve"));
        assertThrows(IllegalArgumentException.class, () -> service.batchUpdate(List.of(1L), "invalid"));
        verifyNoInteractions(commentMapper);
    }

    @Test
    void create_shouldSavePendingCommentAndReturnSanitizedDto() {
        when(articleMapper.selectById(1L)).thenReturn(publishedArticle());
        when(valueOperations.increment(anyString())).thenReturn(1L);
        when(commentMapper.insert(any(Comment.class))).thenAnswer(inv -> {
            Comment saved = inv.getArgument(0);
            saved.setId(99L);
            saved.setCreatedAt(LocalDateTime.of(2026, 12, 23, 12, 0));
            return 1;
        });

        CommentResponse response = service.create(request(), 1L, "1.2.3.4");
        assertEquals(99L, response.getId());
        assertEquals("访客", response.getAuthorName());
        assertNotNull(response.getCreatedAt());

        verify(commentMapper).insert(org.mockito.ArgumentMatchers.<Comment>argThat(c ->
                "pending".equals(c.getStatus())
                        && "1.2.3.4".equals(c.getIpAddress())
                        && "guest@example.com".equals(c.getAuthorEmail())));
    }

    @Test
    void adminReply_insertsApprovedAdminCommentUnderRoot() {
        Comment parent = new Comment();
        parent.setId(30L);
        parent.setArticleId(8L);
        parent.setAuthorName("访客");
        parent.setContent("请问这个方案支持多租户吗");
        parent.setStatus("approved");
        when(commentMapper.selectById(30L)).thenReturn(parent);

        Comment saved = service.adminReply(30L, "  支持的，配置文件里开启即可  ");

        ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
        verify(commentMapper).insert(captor.capture());
        Comment inserted = captor.getValue();
        assertEquals(8L, inserted.getArticleId());
        assertEquals(30L, inserted.getParentId());
        assertEquals("站长", inserted.getAuthorName());
        assertEquals("支持的，配置文件里开启即可", inserted.getContent());
        assertEquals("approved", inserted.getStatus());
        assertTrue(inserted.getIsAdmin());
        assertSame(inserted, saved);
    }

    @Test
    void adminReply_toChildComment_attachesToTopLevelParent() {
        Comment child = new Comment();
        child.setId(31L);
        child.setArticleId(8L);
        child.setParentId(30L);
        child.setAuthorName("访客B");
        child.setContent("同问");
        when(commentMapper.selectById(31L)).thenReturn(child);

        service.adminReply(31L, "一起回复");

        ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
        verify(commentMapper).insert(captor.capture());
        assertEquals(30L, captor.getValue().getParentId());
    }

    @Test
    void adminReply_toUnapprovedComment_approvesParentFirst() {
        Comment pending = new Comment();
        pending.setId(33L);
        pending.setArticleId(8L);
        pending.setAuthorName("访客C");
        pending.setContent("待审核评论");
        pending.setStatus("pending");
        when(commentMapper.selectById(33L)).thenReturn(pending);

        service.adminReply(33L, "感谢支持");

        assertEquals("approved", pending.getStatus());
        verify(commentMapper).updateById(pending);
        verify(commentMapper).insert(any(Comment.class));
    }

    @Test
    void adminReply_rejectsBlankTooLongOrMissingTarget() {
        assertThrows(IllegalArgumentException.class, () -> service.adminReply(99L, "好的"));
        Comment parent = new Comment();
        parent.setId(32L);
        parent.setArticleId(8L);
        when(commentMapper.selectById(32L)).thenReturn(parent);
        assertThrows(IllegalArgumentException.class, () -> service.adminReply(32L, "   "));
        assertThrows(IllegalArgumentException.class, () -> service.adminReply(32L, "x".repeat(501)));
        verify(commentMapper, never()).insert(any(Comment.class));
        verify(commentMapper, never()).updateById(any(Comment.class));
    }
}
