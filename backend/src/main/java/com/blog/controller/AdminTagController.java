package com.blog.controller;

import com.blog.common.Result;
import com.blog.entity.Tag;
import com.blog.mapper.TagMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/tags")
@RequiredArgsConstructor
public class AdminTagController {

    private final TagMapper tagMapper;

    @PostMapping
    public Result<Tag> create(@Valid @RequestBody Tag tag) {
        tagMapper.insert(tag);
        return Result.success(tag);
    }

    @PutMapping("/{id}")
    public Result<Tag> update(@PathVariable Long id, @Valid @RequestBody Tag tag) {
        tag.setId(id);
        tagMapper.updateById(tag);
        return Result.success(tag);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        tagMapper.deleteById(id);
        return Result.success();
    }
}
