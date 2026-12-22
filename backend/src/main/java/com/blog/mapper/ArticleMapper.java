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
}
