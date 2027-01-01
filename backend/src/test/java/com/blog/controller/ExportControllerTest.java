package com.blog.controller;

import com.blog.mapper.ArticleMapper;
import com.blog.mapper.ArticleTagMapper;
import com.blog.mapper.CategoryMapper;
import com.blog.mapper.TagMapper;
import com.blog.repository.ArticleContentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExportControllerTest {

    @Mock
    private ArticleMapper articleMapper;
    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private ArticleTagMapper articleTagMapper;
    @Mock
    private TagMapper tagMapper;
    @Mock
    private ArticleContentRepository articleContentRepository;

    @Test
    void escapeYamlQuotesAndRemovesLineBreaks() {
        assertEquals("a\\\"b\\\\c title", ExportController.escapeYaml("a\"b\\c\r\ntitle"));
        assertEquals("", ExportController.escapeYaml(null));
    }

    @Test
    void resolveContentMdFallsBackToMysqlWhenMongoFails() {
        when(articleContentRepository.findByArticleId(anyLong())).thenThrow(new RuntimeException("mongo down"));
        when(articleMapper.selectContentMdById(7L)).thenReturn("# MySQL 正文");
        ExportController controller = new ExportController(
                articleMapper, categoryMapper, articleTagMapper, tagMapper, articleContentRepository);
        assertEquals("# MySQL 正文", controller.resolveContentMd(7L));
        verify(articleMapper).selectContentMdById(7L);
    }
}
