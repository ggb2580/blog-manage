package com.blog.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuditLogInterceptor auditLogInterceptor;

    @Value("${app.upload-dir:uploads/images}")
    private String uploadDir;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(auditLogInterceptor).addPathPatterns("/api/admin/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // uploadDir = "uploads/images", handler pattern /uploads/** strips /uploads/
        // so we need the parent: file:uploads/ + images/file.ext = uploads/images/file.ext
        String parent = uploadDir.substring(0, uploadDir.lastIndexOf('/') + 1);
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + parent);
    }
}
