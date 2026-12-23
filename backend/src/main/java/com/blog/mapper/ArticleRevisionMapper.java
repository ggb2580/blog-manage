package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.entity.ArticleRevision;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ArticleRevisionMapper extends BaseMapper<ArticleRevision> {

    /** 每篇文章最多保留最近 30 个修订版本 */
    @Delete("DELETE FROM article_revisions WHERE article_id = #{articleId} "
            + "AND id NOT IN (SELECT id FROM (SELECT id FROM article_revisions "
            + "WHERE article_id = #{articleId} ORDER BY id DESC LIMIT 30) t)")
    int trimRevisions(@Param("articleId") Long articleId);
}
