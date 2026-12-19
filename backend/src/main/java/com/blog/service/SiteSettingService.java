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

    @Transactional
    public void updateSettings(Map<String, String> settings) {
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
