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
import java.util.Arrays;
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

    /** 单张图片上限 10MB，单首音频上限 20MB */
    private static final long MAX_IMAGE_SIZE = 10L * 1024 * 1024;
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
            byte[] bytes = file.getBytes();
            if ("image".equals(mediaType)) {
                if (bytes.length > MAX_IMAGE_SIZE) {
                    return Result.error("图片文件不能超过 10MB");
                }
                if (!matchesImageMagic(bytes, ext.toLowerCase())) {
                    return Result.error("文件内容与图片格式不符，请上传真实图片");
                }
            }
            Path targetPath = dir.resolve(fileName);
            Files.write(targetPath, bytes);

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

    /** 通过文件头魔数校验真实图片类型，避免把脚本/HTML 改名为 .png 上传 */
    static boolean matchesImageMagic(byte[] bytes, String lowerExt) {
        if (bytes == null || bytes.length < 2) return false;
        byte[] png = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        return switch (lowerExt) {
            case ".png" -> bytes.length >= 8 && startsWith(bytes, png);
            case ".jpg", ".jpeg" -> bytes.length >= 3
                    && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
            case ".gif" -> bytes.length >= 4 && bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8';
            case ".webp" -> bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                    && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
            case ".bmp" -> bytes[0] == 'B' && bytes[1] == 'M';
            default -> false;
        };
    }

    private static boolean startsWith(byte[] bytes, byte[] prefix) {
        return Arrays.equals(Arrays.copyOf(bytes, prefix.length), prefix);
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
