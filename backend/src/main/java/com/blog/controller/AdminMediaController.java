package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.PageParams;
import com.blog.common.Result;
import com.blog.dto.IdListRequest;
import com.blog.entity.MediaAsset;
import com.blog.mapper.MediaAssetMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;

/** 后台图片/音频素材库 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/media")
public class AdminMediaController {

    private final MediaAssetMapper mediaAssetMapper;

    @Value("${app.upload-dir:uploads/images}")
    private String uploadDir;

    /** 启动时把磁盘上历史上传的文件回填到素材库，避免老文件在列表中不可见 */
    @PostConstruct
    public void syncExistingFiles() {
        Path imageDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path parent = imageDir.getParent();
        Path audioDir = parent != null ? parent.resolve("audio").normalize() : imageDir;
        scanDirectory(imageDir, "image", "/uploads/images/");
        if (!audioDir.equals(imageDir)) {
            scanDirectory(audioDir, "audio", "/uploads/audio/");
        }
    }

    private void scanDirectory(Path dir, String mediaType, String urlPrefix) {
        if (!Files.isDirectory(dir)) return;
        try (Stream<Path> paths = Files.list(dir)) {
            List<Path> files = paths.filter(Files::isRegularFile).toList();
            for (Path file : files) {
                String fileName = file.getFileName().toString();
                if (!fileName.matches("^[0-9a-fA-F-]{36}\\.[a-zA-Z0-9]+$")) continue;
                String url = urlPrefix + fileName;
                if (mediaAssetMapper.selectCount(new LambdaQueryWrapper<MediaAsset>()
                        .eq(MediaAsset::getUrl, url)) > 0) continue;
                MediaAsset asset = new MediaAsset();
                asset.setUrl(url);
                asset.setFileName(fileName);
                asset.setMediaType(mediaType);
                try {
                    asset.setFileSize(Files.size(file));
                } catch (IOException ignored) {
                    // 文件大小缺失不影响素材展示
                }
                try {
                    mediaAssetMapper.insert(asset);
                } catch (Exception e) {
                    log.warn("回填素材记录失败: {}: {}", url, e.getMessage());
                }
            }
        } catch (IOException e) {
            log.warn("扫描素材目录失败: {}: {}", dir, e.getMessage());
        }
    }

    @GetMapping
    public Result<Page<MediaAsset>> list(@RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "20") int size,
                                         @RequestParam(required = false) String type,
                                         @RequestParam(required = false) String keyword) {
        int safePage = PageParams.page(page);
        int safeSize = PageParams.size(size);
        String safeType = type == null || type.isEmpty() ? null : type;
        if (safeType != null && !"image".equals(safeType) && !"audio".equals(safeType)) {
            throw new IllegalArgumentException("无效的素材类型：" + safeType);
        }
        String kw = keyword == null ? null : keyword.trim();
        return Result.success(mediaAssetMapper.selectPage(
                new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<MediaAsset>()
                        .eq(safeType != null, MediaAsset::getMediaType, safeType)
                        .like(kw != null && !kw.isEmpty(), MediaAsset::getFileName, kw)
                        .orderByDesc(MediaAsset::getCreatedAt)
        ));
    }

    /** 批量删除素材：限制单次数量，逐个清理磁盘文件与数据库记录，返回实际删除数量 */
    @PostMapping("/batch-delete")
    public Result<Integer> batchDelete(@RequestBody IdListRequest request) {
        List<Long> ids = request == null ? null : request.getIds();
        if (ids == null || ids.isEmpty()) return Result.error(400, "请选择要删除的素材");
        if (ids.size() > 100) return Result.error(400, "单次最多删除 100 个素材");
        int deleted = 0;
        for (Long id : new java.util.LinkedHashSet<>(ids)) {
            if (id == null) continue;
            MediaAsset asset = mediaAssetMapper.selectById(id);
            if (asset == null) continue;
            deleteLocalFile(asset);
            mediaAssetMapper.deleteById(id);
            deleted++;
        }
        return Result.success(deleted);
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
        Path parent = imagePath.getParent() != null ? imagePath.getParent() : imagePath;
        Path baseDir = "audio".equals(asset.getMediaType())
                ? parent.resolve("audio").normalize()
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
