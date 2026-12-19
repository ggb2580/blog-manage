package com.blog.controller;

import com.blog.common.Result;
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
@RequestMapping("/api/admin/upload")
public class UploadController {

    @Value("${app.upload-dir:uploads/images}")
    private String uploadDir;

    private Path uploadPath;

    @PostConstruct
    public void init() {
        uploadPath = Paths.get(uploadDir);
        try {
            Files.createDirectories(uploadPath);
        } catch (IOException e) {
            log.error("无法创建上传目录: {}", uploadDir, e);
        }
    }

    @PostMapping("/image")
    public Result<UploadResponse> uploadImage(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error("文件不能为空");
        }

        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf("."));
        }

        // Validate image type（不含 svg：SVG 可内嵌脚本，直接访问会触发存储型 XSS）
        String lowerExt = ext.toLowerCase();
        if (!lowerExt.matches("\\.(png|jpg|jpeg|gif|webp|bmp)")) {
            return Result.error("不支持的图片格式，支持：png, jpg, jpeg, gif, webp, bmp");
        }

        String fileName = UUID.randomUUID().toString() + ext;
        try {
            Path targetPath = uploadPath.resolve(fileName);
            Files.copy(file.getInputStream(), targetPath);

            String url = "/uploads/images/" + fileName;
            log.info("图片上传成功: {}", url);

            UploadResponse resp = new UploadResponse();
            resp.setUrl(url);
            resp.setFileName(fileName);
            return Result.success(resp);
        } catch (IOException e) {
            log.error("图片上传失败", e);
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    @lombok.Data
    public static class UploadResponse {
        private String url;
        private String fileName;
    }
}
