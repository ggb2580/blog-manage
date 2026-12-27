package com.blog.controller;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.blog.entity.Article;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.CategoryMapper;
import com.blog.mapper.CommentMapper;
import com.blog.mapper.FriendLinkMapper;
import com.blog.mapper.GuestbookMessageMapper;
import com.blog.mapper.TagMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminDashboardControllerTest {

    @Mock private ArticleMapper articleMapper;
    @Mock private CategoryMapper categoryMapper;
    @Mock private TagMapper tagMapper;
    @Mock private CommentMapper commentMapper;
    @Mock private GuestbookMessageMapper guestbookMapper;
    @Mock private FriendLinkMapper friendLinkMapper;
    @InjectMocks private AdminDashboardController controller;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Article.class);
    }

    @Test
    void dashboardIncludesPendingReviewsAndRecycleBinCount() {
        when(articleMapper.selectList(any())).thenReturn(List.of());
        lenient().when(articleMapper.selectCount(argThat(w -> w != null && w.getSqlSegment().contains("deleted_at")))).thenReturn(4L);
        when(guestbookMapper.selectCount(any())).thenReturn(2L);
        when(friendLinkMapper.selectCount(any())).thenReturn(3L);
        when(commentMapper.selectCount(any())).thenReturn(5L);

        var resp = controller.dashboard().getData();

        assertEquals(2L, resp.getPendingGuestbook());
        assertEquals(3L, resp.getPendingFriendLinks());
        assertEquals(4L, resp.getRecycleBinCount());
        assertEquals(5L, resp.getPendingComments());
    }
}
