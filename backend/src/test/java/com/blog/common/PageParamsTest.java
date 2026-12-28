package com.blog.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PageParamsTest {

    @Test
    void pageFallsBackToOneForNonPositiveOrNull() {
        assertEquals(1, PageParams.page(null));
        assertEquals(1, PageParams.page(0));
        assertEquals(1, PageParams.page(-5));
        assertEquals(3, PageParams.page(3));
    }

    @Test
    void sizeFallsBackToDefaultAndCapsAtMax() {
        assertEquals(PageParams.DEFAULT_SIZE, PageParams.size(null));
        assertEquals(PageParams.DEFAULT_SIZE, PageParams.size(0));
        assertEquals(PageParams.DEFAULT_SIZE, PageParams.size(-1));
        assertEquals(15, PageParams.size(15));
        assertEquals(PageParams.MAX_SIZE, PageParams.size(100000));
    }
}
