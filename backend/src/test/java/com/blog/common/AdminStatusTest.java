package com.blog.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdminStatusTest {

    @Test
    void validateReviewAcceptsEmptyAndKnownStatuses() {
        assertNull(AdminStatus.validateReview(null));
        assertNull(AdminStatus.validateReview(""));
        assertEquals("pending", AdminStatus.validateReview("pending"));
        assertEquals("approved", AdminStatus.validateReview("approved"));
        assertEquals("rejected", AdminStatus.validateReview("rejected"));
    }

    @Test
    void validateReviewRejectsUnknownValues() {
        assertThrows(IllegalArgumentException.class, () -> AdminStatus.validateReview("published"));
        assertThrows(IllegalArgumentException.class, () -> AdminStatus.validateReview("APPROVED"));
    }
}
