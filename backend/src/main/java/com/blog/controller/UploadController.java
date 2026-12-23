package com.blog.controller;

import com.blog.common.Result;
import com.blog.entity.MediaAsset;
import com.blog.mapper.MediaAssetMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/upload")
public class UploadController {

    private final MediaAssetMapper mediaAssetMapper;

    /** 单首音频上限 20MB */
    private static final long MAX_AUDIO_SIZE = 20L * 1024 * 1024;

    @Value("${app.upload-dir:uploads/images}")
    private String uploadDir;

    private Path imagePath;
    private Path audioPath;

    @PostConstruct
    public void init() {
        imagePath = Paths.get(uploadDir).toAbsolutePath().normalize();
        // uploadDir 形如 uploads/images，音频放到同级 uploads/audio 下
        Path basePath = imagePath.getParent() != null ? imagePath.getParent() : imagePath;
        audioPath = basePath.resolve("audio");
        try {
            Files.createDirectories(imagePath);
            Files.createDirectories(audioPath);
        } catch (IOException e) {
            log.error("无法创建上传目录: {}", uploadDir, e);
        }
    }

    @PostMapping("/image")
    public Result<UploadResponse> uploadImage(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error("文件不能为空");
        }

        String ext = extractExt(file.getOriginalFilename());

        // Validate image type（不含 svg：SVG 可内嵌脚本，直接访问会触发存储型 XSS）
        String lowerExt = ext.toLowerCase();
        if (!lowerExt.matches("\\.(png|jpg|jpeg|gif|webp|bmp)")) {
            return Result.error("不支持的图片格式，支持：png, jpg, jpeg, gif, webp, bmp");
        }

        return saveFile(file, ext, imagePath, "/uploads/images/", "image", "图片");
    }

    @PostMapping("/audio")
    public Result<UploadResponse> uploadAudio(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error("文件不能为空");
        }
        if (file.getSize() > MAX_AUDIO_SIZE) {
            return Result.error("音频文件不能超过 20MB");
        }

        String ext = extractExt(file.getOriginalFilename());

        // 仅允许常见音频格式；文件以 UUID 重命名并通过静态资源访问，不会被当作脚本执行
        String lowerExt = ext.toLowerCase();
        if (!lowerExt.matches("\\.(mp3|wav|ogg|m4a|flac|aac)")) {
            return Result.error("不支持的音频格式，支持：mp3, wav, ogg, m4a, flac, aac");
        }

        return saveFile(file, ext, audioPath, "/uploads/audio/", "audio", "音频");
    }

    private Result<UploadResponse> saveFile(MultipartFile file, String ext, Path dir, String urlPrefix,
                                            String mediaType, String label) {
        String fileName = UUID.randomUUID().toString() + ext;
        try {
            Path targetPath = dir.resolve(fileName);
            Files.copy(file.getInputStream(), targetPath);

            String url = urlPrefix + fileName;
            log.info("{}上传成功: {}", label, url);

            // 记录到素材库（失败不影响上传本身）
            try {
                MediaAsset asset = new MediaAsset();
                asset.setUrl(url);
                asset.setFileName(fileName);
                asset.setMediaType(mediaType);
                asset.setFileSize(file.getSize());
                mediaAssetMapper.insert(asset);
            } catch (Exception e) {
                log.warn("素材库记录失败: {}", url, e);
            }

            UploadResponse resp = new UploadResponse();
            resp.setUrl(url);
            resp.setFileName(fileName);
            return Result.success(resp);
        } catch (IOException e) {
            log.error("{}上传失败", label, e);
            return Result.error("上传失败，请稍后重试");
        }
    }

    private String extractExt(String originalName) {
        if (originalName != null && originalName.contains(".")) {
            return originalName.substring(originalName.lastIndexOf("."));
        }
        return "";
    }

    @lombok.Data
    public static class UploadResponse {
        private String url;
        private String fileName;
    }
}
