package com.blog.service;

import com.blog.mapper.SiteSettingMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SiteSettingServiceTest {

    @Mock
    private SiteSettingMapper siteSettingMapper;

    @Test
    void validateRejectsBadKeyOverlongValueAndTooManyItems() {
        assertThrows(IllegalArgumentException.class, () -> SiteSettingService.validate(Map.of("Bad-Key", "x")));
        assertThrows(IllegalArgumentException.class, () -> SiteSettingService.validate(Map.of("1key", "x")));
        assertThrows(IllegalArgumentException.class, () -> SiteSettingService.validate(Map.of("site_title", "a".repeat(20001))));
        Map<String, String> many = new HashMap<>();
        for (int i = 0; i < 101; i++) many.put("key_" + i, "v");
        assertThrows(IllegalArgumentException.class, () -> SiteSettingService.validate(many));
    }

    @Test
    void updateSettingsValidatesBeforeTouchingDatabase() {
        SiteSettingService service = new SiteSettingService(siteSettingMapper);
        assertThrows(IllegalArgumentException.class, () -> service.updateSettings(Map.of("bad key!", "v")));
        assertThrows(IllegalArgumentException.class, () -> service.updateSettings(null));
        verifyNoInteractions(siteSettingMapper);
    }

    @Test
    void updateSettingsInsertsNewKey() {
        when(siteSettingMapper.selectOne(any())).thenReturn(null);
        SiteSettingService service = new SiteSettingService(siteSettingMapper);
        service.updateSettings(Map.of("site_title", "新标题"));
        verify(siteSettingMapper).insert(any(com.blog.entity.SiteSetting.class));
    }
}
