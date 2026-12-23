package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.Result;
import com.blog.entity.MediaAsset;
import com.blog.mapper.MediaAssetMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** 后台图片/音频素材库 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/media")
public class AdminMediaController {

    private final MediaAssetMapper mediaAssetMapper;

    @Value("${app.upload-dir:uploads/images}")
    private String uploadDir;

    @GetMapping
    public Result<Page<MediaAsset>> list(@RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "20") int size,
                                         @RequestParam(required = false) String type) {
        return Result.success(mediaAssetMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<MediaAsset>()
                        .eq(type != null && !type.isEmpty(), MediaAsset::getMediaType, type)
                        .orderByDesc(MediaAsset::getCreatedAt)
        ));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        MediaAsset asset = mediaAssetMapper.selectById(id);
        if (asset == null) return Result.error(404, "素材不存在");
        deleteLocalFile(asset);
        mediaAssetMapper.deleteById(id);
        return Result.success();
    }

    private void deleteLocalFile(MediaAsset asset) {
        String url = asset.getUrl();
        if (url == null || !url.startsWith("/uploads/")) return;
        String fileName = url.substring(url.lastIndexOf('/') + 1);
        if (!fileName.matches("^[0-9a-fA-F-]{36}\\.[a-zA-Z0-9]+$")) return;

        Path imagePath = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path baseDir = "audio".equals(asset.getMediaType())
                ? imagePath.getParent().resolve("audio").normalize()
                : imagePath;
        Path target = baseDir.resolve(fileName).normalize();
        if (!target.startsWith(baseDir)) return;
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("删除素材文件失败: {}", target, e);
        }
    }
}
