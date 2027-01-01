package com.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.entity.SiteSetting;
import com.blog.mapper.SiteSettingMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SiteSettingService {

    private final SiteSettingMapper siteSettingMapper;

    public Map<String, String> getAllSettings() {
        List<SiteSetting> list = siteSettingMapper.selectList(null);
        Map<String, String> map = new HashMap<>();
        for (SiteSetting s : list) {
            map.put(s.getSettingKey(), s.getSettingValue());
        }
        return map;
    }

    public String getSetting(String key) {
        SiteSetting s = siteSettingMapper.selectOne(
                new LambdaQueryWrapper<SiteSetting>().eq(SiteSetting::getSettingKey, key));
        return s != null ? s.getSettingValue() : null;
    }

    private static final int MAX_SETTINGS_PER_UPDATE = 100;
    private static final int MAX_VALUE_LENGTH = 20000;
    private static final java.util.regex.Pattern KEY_PATTERN = java.util.regex.Pattern.compile("^[a-z][a-z0-9_]{1,60}$");

    /** 校验设置项：键名只允许小写字母/数字/下划线，限制单值与单次提交数量，避免写入脏数据 */
    static void validate(Map<String, String> settings) {
        if (settings == null) {
            throw new IllegalArgumentException("设置内容不能为空");
        }
        if (settings.size() > MAX_SETTINGS_PER_UPDATE) {
            throw new IllegalArgumentException("单次最多保存 " + MAX_SETTINGS_PER_UPDATE + " 项设置");
        }
        for (Map.Entry<String, String> entry : settings.entrySet()) {
            String key = entry.getKey();
            if (key == null || !KEY_PATTERN.matcher(key).matches()) {
                throw new IllegalArgumentException("非法的设置项名称：" + key);
            }
            String value = entry.getValue();
            if (value != null && value.length() > MAX_VALUE_LENGTH) {
                throw new IllegalArgumentException("设置项 " + key + " 内容过长（最多 " + MAX_VALUE_LENGTH + " 字符）");
            }
        }
    }

    @Transactional
    public void updateSettings(Map<String, String> settings) {
        validate(settings);
        for (Map.Entry<String, String> entry : settings.entrySet()) {
            SiteSetting existing = siteSettingMapper.selectOne(
                    new LambdaQueryWrapper<SiteSetting>().eq(SiteSetting::getSettingKey, entry.getKey()));

            if (existing != null) {
                existing.setSettingValue(entry.getValue());
                siteSettingMapper.updateById(existing);
            } else {
                SiteSetting s = new SiteSetting();
                s.setSettingKey(entry.getKey());
                s.setSettingValue(entry.getValue());
                siteSettingMapper.insert(s);
            }
        }
    }
}
