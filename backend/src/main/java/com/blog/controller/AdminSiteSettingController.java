package com.blog.controller;

import com.blog.common.Result;
import com.blog.service.SiteSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/site-settings")
@RequiredArgsConstructor
public class AdminSiteSettingController {

    private final SiteSettingService siteSettingService;

    @GetMapping
    public Result<Map<String, String>> getSettings() {
        return Result.success(siteSettingService.getAllSettings());
    }

    @PutMapping
    public Result<Void> updateSettings(@RequestBody Map<String, String> settings) {
        siteSettingService.updateSettings(settings);
        return Result.success();
    }
}
