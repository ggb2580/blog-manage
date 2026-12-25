package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.Result;
import com.blog.entity.MediaAsset;
import com.blog.mapper.MediaAssetMapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminMediaControllerTest {

    @Mock
    private MediaAssetMapper mediaAssetMapper;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), MediaAsset.class);
    }

    @Test
    void listWorksWithoutKeywordAndType() {
        Page<MediaAsset> page = new Page<>();
        when(mediaAssetMapper.selectPage(any(Page.class), any())).thenReturn(page);
        AdminMediaController controller = new AdminMediaController(mediaAssetMapper);

        Result<Page<MediaAsset>> result = controller.list(1, 20, null, null);

        assertEquals(200, result.getCode());
        verify(mediaAssetMapper).selectPage(any(Page.class), any());
    }

    @Test
    void listTrimsKeywordBeforeQuery() {
        Page<MediaAsset> page = new Page<>();
        when(mediaAssetMapper.selectPage(any(Page.class), any())).thenReturn(page);
        AdminMediaController controller = new AdminMediaController(mediaAssetMapper);

        controller.list(1, 20, "image", "  logo  ");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaQueryWrapper<MediaAsset>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(mediaAssetMapper).selectPage(any(Page.class), captor.capture());
        captor.getValue().getSqlSegment();
        assertTrue(captor.getValue().getParamNameValuePairs().values().stream()
                .anyMatch(v -> String.valueOf(v).contains("logo") && !String.valueOf(v).contains("  ")));
    }
}
