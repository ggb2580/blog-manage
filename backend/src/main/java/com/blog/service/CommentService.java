package com.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.AdminStatus;
import com.blog.common.BatchIds;
import com.blog.common.NotFoundException;
import com.blog.common.PageParams;
import com.blog.dto.CommentCreateRequest;
import com.blog.dto.CommentResponse;
import com.blog.entity.Article;
import com.blog.entity.Comment;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.CommentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommentService {

    private static final String RATE_MINUTE_PREFIX = "comment:rate:min:";
    private static final String RATE_HOUR_PREFIX = "comment:rate:hour:";
    private static final int MAX_PER_MINUTE = 1;
    private static final int MAX_PER_HOUR = 10;
    private static final int MAX_REPLY_LENGTH = 500;

    private final CommentMapper commentMapper;
    private final ArticleMapper articleMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final MailService mailService;
    private final SensitiveWordService sensitiveWordService;

    public List<CommentResponse> getApprovedComments(Long articleId) {
        List<Comment> all = commentMapper.selectList(
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getArticleId, articleId)
                        .eq(Comment::getStatus, "approved")
                        .orderByAsc(Comment::getCreatedAt)
        );
        // 仅已审核通过的顶级评论可作为父节点；父评论被删除/拒绝时子回复提升为顶层，避免内容丢失。
        // 公开接口只展示两级（顶层 + 回复），二级以上的回复统一扁平挂到所属顶层评论下，
        // 否则“回复的回复”会因为没有设置 replies 而在接口输出里凭空消失。
        Map<Long, Comment> visibleById = all.stream().collect(Collectors.toMap(Comment::getId, c -> c));
        Map<Long, Long> rootIdById = new HashMap<>();
        for (Comment c : all) {
            rootIdById.put(c.getId(), resolveRootCommentId(c, visibleById));
        }
        List<CommentResponse> topLevel = new ArrayList<>();
        Map<Long, List<CommentResponse>> replies = new HashMap<>();
        // 先归集所有回复，保证顶层评论组装时 replies 已经完整
        for (Comment c : all) {
            Long rootId = rootIdById.get(c.getId());
            if (!rootId.equals(c.getId())) {
                CommentResponse dto = toPublicDto(c);
                dto.setParentId(rootId);
                replies.computeIfAbsent(rootId, k -> new ArrayList<>()).add(dto);
            }
        }
        for (Comment c : all) {
            if (rootIdById.get(c.getId()).equals(c.getId())) {
                CommentResponse dto = toPublicDto(c);
                dto.setParentId(null);
                dto.setReplies(replies.getOrDefault(c.getId(), List.of()));
                topLevel.add(dto);
            }
        }
        return topLevel;
    }

    /** 沿 parentId 向上回溯到可见的顶层评论；遇到不可见父级或异常环时以当前节点为根 */
    private static Long resolveRootCommentId(Comment comment, Map<Long, Comment> visibleById) {
        Long rootId = comment.getId();
        Set<Long> visited = new HashSet<>();
        visited.add(rootId);
        Long parentId = comment.getParentId();
        while (parentId != null && visibleById.containsKey(parentId) && visited.add(parentId)) {
            rootId = parentId;
            parentId = visibleById.get(parentId).getParentId();
        }
        return rootId;
    }

    public Page<Comment> getAllComments(int page, int size, String status) {
        return getAllComments(page, size, status, null, null);
    }

    public Page<Comment> getAllComments(int page, int size, String status, String keyword, Long articleId) {
        int safePage = PageParams.page(page);
        int safeSize = PageParams.size(size);
        String kw = keyword == null ? null : keyword.trim();
        String safeStatus = AdminStatus.validateReview(status);
        Page<Comment> p = commentMapper.selectPage(
                new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<Comment>()
                        .eq(safeStatus != null, Comment::getStatus, safeStatus)
                        .eq(articleId != null, Comment::getArticleId, articleId)
                        .and(kw != null && !kw.isEmpty(), w -> w.like(Comment::getContent, kw)
                                .or().like(Comment::getAuthorName, kw))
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
    public CommentResponse create(CommentCreateRequest request, Long articleId, String ipAddress) {
        Article article = articleMapper.selectById(articleId);
        if (article == null || !"published".equals(article.getStatus())
                || !Boolean.TRUE.equals(article.getIsPublic()) || article.getDeletedAt() != null) {
            throw new IllegalArgumentException("文章不存在或未发布");
        }
        if (request.getParentId() != null) {
            Comment parent = commentMapper.selectById(request.getParentId());
            if (parent == null || !articleId.equals(parent.getArticleId()) || !"approved".equals(parent.getStatus())) {
                throw new IllegalArgumentException("回复的评论不存在");
            }
        }
        // 先做内容合规校验再计限流次数：被敏感词拦截的评论不应消耗用户每分钟 1 条的配额，
        // 否则用户删掉敏感词改写后会被"评论太频繁"卡住一分钟
        sensitiveWordService.check(request.getContent());
        checkRateLimit(ipAddress);

        Comment comment = new Comment();
        comment.setArticleId(articleId);
        comment.setParentId(request.getParentId());
        comment.setAuthorName(request.getAuthorName().trim());
        comment.setAuthorEmail(
                request.getAuthorEmail() == null || request.getAuthorEmail().isBlank()
                        ? null : request.getAuthorEmail().trim());
        comment.setContent(request.getContent().trim());
        comment.setStatus("pending");
        comment.setIpAddress(ipAddress);
        commentMapper.insert(comment);
        mailService.notifyAdmin("博客有新评论待审核",
                article.getTitle() + "\n" + comment.getAuthorName() + "：" + comment.getContent()
                        + "\n\n请到后台「评论管理」审核。");
        return toPublicDto(comment);
    }

    /** 同一 IP 每分钟 1 条、每小时 10 条；Redis 不可用时仅告警不阻断主流程（与登录限流策略一致） */
    private void checkRateLimit(String ipAddress) {
        String keyIp = ipAddress == null || ipAddress.isBlank() ? "unknown" : ipAddress;
        try {
            Long minuteCount = incrementWithExpire(RATE_MINUTE_PREFIX + keyIp, 60);
            if (minuteCount != null && minuteCount > MAX_PER_MINUTE) {
                throw new IllegalArgumentException("评论太频繁，请稍后再试");
            }
            Long hourCount = incrementWithExpire(RATE_HOUR_PREFIX + keyIp, 3600);
            if (hourCount != null && hourCount > MAX_PER_HOUR) {
                throw new IllegalArgumentException("评论次数过多，请一小时后再试");
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.warn("评论限流检查失败，Redis 可能不可用: {}", e.getMessage());
        }
    }

    private Long incrementWithExpire(String key, long seconds) {
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, seconds, TimeUnit.SECONDS);
        }
        return count;
    }

    private static CommentResponse toPublicDto(Comment c) {
        CommentResponse dto = new CommentResponse();
        dto.setId(c.getId());
        dto.setParentId(c.getParentId());
        dto.setAuthorName(c.getAuthorName());
        dto.setContent(c.getContent());
        dto.setIsAdmin(Boolean.TRUE.equals(c.getIsAdmin()));
        dto.setCreatedAt(c.getCreatedAt());
        return dto;
    }

    /**
     * 站长回复：直接以已通过状态写入，前台展示带「站长」标识。
     * 评论只有两级结构，回复子评论时统一挂到其顶级父评论下。
     */
    @Transactional
    public Comment adminReply(Long parentId, String content) {
        Comment parent = commentMapper.selectById(parentId);
        if (parent == null) {
            throw new IllegalArgumentException("评论不存在或已删除");
        }
        String text = content == null ? "" : content.trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException("回复内容不能为空");
        }
        if (text.length() > MAX_REPLY_LENGTH) {
            throw new IllegalArgumentException("回复内容不能超过 " + MAX_REPLY_LENGTH + " 字");
        }
        sensitiveWordService.check(text);

        // 站长回复即认可该评论：父评论尚未通过时一并恢复为已通过，避免回复被当作孤儿子评论提升为顶层
        if (!"approved".equals(parent.getStatus())) {
            parent.setStatus("approved");
            commentMapper.updateById(parent);
        }

        Comment reply = new Comment();
        reply.setArticleId(parent.getArticleId());
        reply.setParentId(parent.getParentId() != null ? parent.getParentId() : parent.getId());
        reply.setAuthorName("站长");
        reply.setContent(text);
        reply.setStatus("approved");
        reply.setIsAdmin(true);
        commentMapper.insert(reply);
        return reply;
    }

    @Transactional
    public void approve(Long id) {
        Comment c = requireComment(id);
        c.setStatus("approved");
        commentMapper.updateById(c);
        // 审核通过后，若有被回复人邮箱则发送回复通知
        if (c.getParentId() != null) {
            Comment parent = commentMapper.selectById(c.getParentId());
            if (parent != null && parent.getAuthorEmail() != null && !parent.getAuthorEmail().isBlank()) {
                mailService.send(parent.getAuthorEmail(), "有人在博客回复了你的评论",
                        parent.getAuthorName() + "，你好：\n\n" + c.getAuthorName() + " 回复了你："
                                + c.getContent() + "\n\n原文：" + parent.getContent());
            }
        }
    }

    @Transactional
    public void reject(Long id) {
        Comment c = requireComment(id);
        c.setStatus("rejected");
        commentMapper.updateById(c);
    }

    @Transactional
    public void delete(Long id) {
        requireComment(id);
        commentMapper.deleteById(id);
    }

    private Comment requireComment(Long id) {
        Comment c = commentMapper.selectById(id);
        if (c == null) throw new NotFoundException("评论不存在：" + id);
        return c;
    }

    /** 评论批量审核/删除，整体事务保证不出现部分成功 */
    @Transactional
    public void batchUpdate(List<Long> ids, String action) {
        List<Long> safeIds = BatchIds.normalize(ids, "评论");
        if (!List.of("approve", "reject", "delete").contains(action)) {
            throw new IllegalArgumentException("不支持的批量操作");
        }
        for (Long id : safeIds) {
            switch (action) {
                case "approve" -> approve(id);
                case "reject" -> reject(id);
                case "delete" -> delete(id);
                default -> throw new IllegalArgumentException("不支持的批量操作");
            }
        }
    }
}
