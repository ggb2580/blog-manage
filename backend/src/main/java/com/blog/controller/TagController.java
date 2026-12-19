package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.common.Result;
import com.blog.entity.Tag;
import com.blog.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tags")
@RequiredArgsConstructor
public class TagController {

    private final TagMapper tagMapper;

    @GetMapping
    public Result<List<Tag>> list() {
        List<Tag> tags = tagMapper.selectList(
                new LambdaQueryWrapper<Tag>().orderByAsc(Tag::getName));
        return Result.success(tags);
    }

    @GetMapping("/{id}")
    public Result<Tag> detail(@PathVariable Long id) {
        Tag tag = tagMapper.selectById(id);
        if (tag == null) return Result.error(404, "标签不存在");
        return Result.success(tag);
    }
}
