package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.common.Result;
import com.blog.entity.ArticleTag;
import com.blog.entity.Tag;
import com.blog.mapper.ArticleTagMapper;
import com.blog.mapper.TagMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/tags")
@RequiredArgsConstructor
public class AdminTagController {

    private final TagMapper tagMapper;
    private final ArticleTagMapper articleTagMapper;

    @GetMapping
    public Result<List<Tag>> list() {
        return Result.success(tagMapper.selectList(new LambdaQueryWrapper<Tag>().orderByAsc(Tag::getId)));
    }

    @PostMapping
    public Result<Tag> create(@Valid @RequestBody Tag tag) {
        String name = tag.getName() == null ? "" : tag.getName().trim();
        if (name.isEmpty()) return Result.error(400, "标签名称不能为空");
        if (nameExists(name, null)) return Result.error(400, "标签名称已存在");
        tag.setName(name);
        tagMapper.insert(tag);
        return Result.success(tag);
    }

    @PutMapping("/{id}")
    public Result<Tag> update(@PathVariable Long id, @Valid @RequestBody Tag tag) {
        if (tagMapper.selectById(id) == null) return Result.error(404, "标签不存在");
        String name = tag.getName() == null ? "" : tag.getName().trim();
        if (name.isEmpty()) return Result.error(400, "标签名称不能为空");
        if (nameExists(name, id)) return Result.error(400, "标签名称已存在");
        tag.setId(id);
        tag.setName(name);
        tagMapper.updateById(tag);
        return Result.success(tag);
    }

    private boolean nameExists(String name, Long excludeId) {
        LambdaQueryWrapper<Tag> q = new LambdaQueryWrapper<Tag>().eq(Tag::getName, name);
        if (excludeId != null) q.ne(Tag::getId, excludeId);
        Long count = tagMapper.selectCount(q);
        return count != null && count > 0;
    }

    @DeleteMapping("/{id}")
    @Transactional
    public Result<Void> delete(@PathVariable Long id) {
        if (tagMapper.selectById(id) == null) return Result.error(404, "标签不存在");
        // 先清理文章与标签的关联，避免 article_tags 留下指向已删除标签的脏数据
        articleTagMapper.delete(new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getTagId, id));
        tagMapper.deleteById(id);
        return Result.success();
    }
}
