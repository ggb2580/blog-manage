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
        String[] keys = {
                "site_title", "site_description", "bg_type", "bg_colors", "bg_image",
                // 背景效果参数：粒子数量、彩带（参考站同款流动彩带）数量/速度/变化节奏/透明度/配色
                "particle_count", "bg_ribbons_count", "bg_ribbons_speed", "bg_ribbons_rhythm", "bg_ribbons_alpha", "bg_ribbons_palette", "bg_ribbons_scope",
                "about_content", "about_social",
                // 首页展示配置
                "site_avatar", "home_bio", "site_start_date", "home_announcements", "home_links",
                // 音乐播放器配置
                "music_enabled", "music_playlist",
                // 首页时钟问候语（按时段生效）
                "clock_greetings"
        };
        for (String key : keys) {
            filtered.put(key, all.getOrDefault(key, ""));
        }
        return Result.success(filtered);
    }
}
