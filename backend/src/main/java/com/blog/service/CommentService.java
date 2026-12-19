package com.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.entity.Article;
import com.blog.entity.Comment;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.CommentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentMapper commentMapper;
    private final ArticleMapper articleMapper;

    public List<Comment> getApprovedComments(Long articleId) {
        List<Comment> all = commentMapper.selectList(
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getArticleId, articleId)
                        .eq(Comment::getStatus, "approved")
                        .orderByAsc(Comment::getCreatedAt)
        );
        // 将评论组织为 顶级评论 + 子回复
        List<Comment> topLevel = new ArrayList<>();
        Map<Long, List<Comment>> replies = all.stream()
                .filter(c -> c.getParentId() != null)
                .collect(Collectors.groupingBy(Comment::getParentId));

        for (Comment c : all) {
            if (c.getParentId() == null) {
                c.setReplies(replies.getOrDefault(c.getId(), List.of()));
                topLevel.add(c);
            }
        }
        return topLevel;
    }

    public Page<Comment> getAllComments(int page, int size, String status) {
        Page<Comment> p = commentMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<Comment>()
                        .eq(status != null && !status.isEmpty(), Comment::getStatus, status)
                        .orderByDesc(Comment::getCreatedAt)
        );
        // 填充文章标题
        Set<Long> articleIds = p.getRecords().stream()
                .map(Comment::getArticleId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (!articleIds.isEmpty()) {
            Map<Long, String> titleMap = articleMapper.selectBatchIds(new ArrayList<>(articleIds))
                    .stream().collect(Collectors.toMap(Article::getId, Article::getTitle));
            p.getRecords().forEach(c -> c.setArticleTitle(titleMap.get(c.getArticleId())));
        }
        return p;
    }

    @Transactional
    public Comment create(Comment comment, String ipAddress) {
        comment.setStatus("pending");
        comment.setIpAddress(ipAddress);
        commentMapper.insert(comment);
        return comment;
    }

    @Transactional
    public void approve(Long id) {
        Comment c = commentMapper.selectById(id);
        if (c != null) {
            c.setStatus("approved");
            commentMapper.updateById(c);
        }
    }

    @Transactional
    public void reject(Long id) {
        Comment c = commentMapper.selectById(id);
        if (c != null) {
            c.setStatus("rejected");
            commentMapper.updateById(c);
        }
    }

    @Transactional
    public void delete(Long id) {
        commentMapper.deleteById(id);
    }
}
