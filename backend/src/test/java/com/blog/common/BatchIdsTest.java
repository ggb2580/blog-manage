package com.blog.common;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BatchIdsTest {

    @Test
    void normalizeRejectsNullOrEmpty() {
        assertEquals("请选择要处理的留言", assertThrows(IllegalArgumentException.class,
                () -> BatchIds.normalize(null, "留言")).getMessage());
        assertEquals("请选择要处理的留言", assertThrows(IllegalArgumentException.class,
                () -> BatchIds.normalize(Collections.emptyList(), "留言")).getMessage());
        assertEquals("请选择要处理的留言", assertThrows(IllegalArgumentException.class,
                () -> BatchIds.normalize(Arrays.asList(null, null), "留言")).getMessage());
    }

    @Test
    void normalizeRejectsOversizedBeforeDeduplication() {
        List<Long> many = Collections.nCopies(101, 1L);
        assertEquals("单次最多处理 100 条留言", assertThrows(IllegalArgumentException.class,
                () -> BatchIds.normalize(many, "留言")).getMessage());
    }

    @Test
    void normalizeFiltersNullAndDuplicatesKeepingOrder() {
        assertEquals(List.of(3L, 1L, 2L), BatchIds.normalize(Arrays.asList(3L, null, 1L, 3L, 2L, null), "留言"));
    }
}
