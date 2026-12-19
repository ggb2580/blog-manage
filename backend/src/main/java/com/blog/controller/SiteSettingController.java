package com.blog.controller;

import com.blog.common.Result;
import com.blog.service.SiteSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/site-settings")
@RequiredArgsConstructor
public class SiteSettingController {

    private final SiteSettingService siteSettingService;

    @GetMapping
    public Result<Map<String, String>> getSettings() {
        Map<String, String> all = siteSettingService.getAllSettings();
        Map<String, String> filtered = new HashMap<>();
        String[] keys = {"site_title", "site_description", "bg_type", "bg_colors", "bg_image", "about_content", "about_social"};
        for (String key : keys) {
            filtered.put(key, all.getOrDefault(key, ""));
        }
        return Result.success(filtered);
    }
}
