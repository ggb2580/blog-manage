package com.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.Result;
import com.blog.dto.IdListRequest;
import com.blog.entity.MediaAsset;
import com.blog.mapper.MediaAssetMapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import java.util.Arrays;
import java.util.List;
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
    void batchDeleteRejectsEmptyAndOversizedRequests() {
        AdminMediaController controller = new AdminMediaController(mediaAssetMapper);
        IdListRequest empty = new IdListRequest();
        assertEquals(400, controller.batchDelete(empty).getCode());
        IdListRequest tooMany = new IdListRequest();
        tooMany.setIds(java.util.stream.LongStream.rangeClosed(1, 101).boxed().toList());
        assertEquals(400, controller.batchDelete(tooMany).getCode());
        verifyNoInteractions(mediaAssetMapper);
    }

    @Test
    void batchDeleteSkipsMissingAssetsAndCountsDeleted() {
        MediaAsset first = new MediaAsset();
        first.setId(1L);
        first.setUrl("/not-a-local-url");
        when(mediaAssetMapper.selectById(1L)).thenReturn(first);
        when(mediaAssetMapper.selectById(2L)).thenReturn(null);
        AdminMediaController controller = new AdminMediaController(mediaAssetMapper);
        IdListRequest req = new IdListRequest();
        req.setIds(Arrays.asList(1L, 2L, 1L));

        Result<Integer> result = controller.batchDelete(req);

        assertEquals(200, result.getCode());
        assertEquals(1, result.getData());
        verify(mediaAssetMapper, times(1)).deleteById(1L);
        verify(mediaAssetMapper, never()).deleteById(2L);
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
