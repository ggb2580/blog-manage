package com.blog.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Locale;

/** 敏感词过滤：词库来自后台「系统设置 → 敏感词」，支持逗号/换行分隔，留空则不启用 */
@Service
@RequiredArgsConstructor
public class SensitiveWordService {

    private final SiteSettingService siteSettingService;

    public void check(String text) {
        if (text == null || text.isBlank()) return;
        String raw = siteSettingService.getSetting("sensitive_words");
        if (raw == null || raw.isBlank()) return;
        String lower = text.toLowerCase(Locale.ROOT);
        for (String word : raw.split("[,，\\n\\r;；]+")) {
            String w = word.trim().toLowerCase(Locale.ROOT);
            if (!w.isEmpty() && lower.contains(w)) {
                throw new IllegalArgumentException("内容包含不允许的词语，请修改后再试");
            }
        }
    }
}
