package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.entity.Article;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ArticleMapper extends BaseMapper<Article> {

    /** 按需读取正文冗余副本（MongoDB 不可用时的兜底来源）。 */
    @Select("SELECT content_md FROM articles WHERE id = #{id}")
    String selectContentMdById(@Param("id") Long id);

    /** 仅更新正文冗余副本，避免触碰其他字段。 */
    @Update("UPDATE articles SET content_md = #{contentMd} WHERE id = #{id}")
    int updateContentMd(@Param("id") Long id, @Param("contentMd") String contentMd);

    /** 上一篇：已发布文章中按发布时间向前找最近一篇（同时间用 id 兜底） */
    @Select("SELECT id, title, slug FROM articles WHERE status = 'published' AND is_public = 1 AND deleted_at IS NULL "
            + "AND (created_at < #{createdAt} OR (created_at = #{createdAt} AND id < #{id})) "
            + "ORDER BY created_at DESC, id DESC LIMIT 1")
    Article selectPrevious(@Param("id") Long id, @Param("createdAt") java.time.LocalDateTime createdAt);

    /** 下一篇：已发布文章中按发布时间向后找最近一篇 */
    @Select("SELECT id, title, slug FROM articles WHERE status = 'published' AND is_public = 1 AND deleted_at IS NULL "
            + "AND (created_at > #{createdAt} OR (created_at = #{createdAt} AND id > #{id})) "
            + "ORDER BY created_at ASC, id ASC LIMIT 1")
    Article selectNext(@Param("id") Long id, @Param("createdAt") java.time.LocalDateTime createdAt);
}
