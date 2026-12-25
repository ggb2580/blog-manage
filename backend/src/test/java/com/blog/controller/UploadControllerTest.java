package com.blog.controller;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class UploadControllerTest {

    @Test
    void recognizesRealImageHeaders() {
        byte[] png = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        assertTrue(UploadController.matchesImageMagic(png, ".png"));

        byte[] jpg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0, 0, 0, 0, 0};
        assertTrue(UploadController.matchesImageMagic(jpg, ".jpg"));
        assertTrue(UploadController.matchesImageMagic(jpg, ".jpeg"));

        byte[] webp = "RIFF____WEBP".getBytes(StandardCharsets.US_ASCII);
        assertTrue(UploadController.matchesImageMagic(webp, ".webp"));

        byte[] gif = "GIF89a______".getBytes(StandardCharsets.US_ASCII);
        assertTrue(UploadController.matchesImageMagic(gif, ".gif"));

        byte[] bmp = "BM_________".getBytes(StandardCharsets.US_ASCII);
        assertTrue(UploadController.matchesImageMagic(bmp, ".bmp"));
    }

    @Test
    void rejectsSpoofedOrMismatchedFiles() {
        byte[] html = "<html><script>alert(1)</script></html>         ".getBytes(StandardCharsets.UTF_8);
        assertFalse(UploadController.matchesImageMagic(html, ".png"));
        assertFalse(UploadController.matchesImageMagic(html, ".jpg"));
        byte[] png = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        assertFalse(UploadController.matchesImageMagic(png, ".gif"));
        assertFalse(UploadController.matchesImageMagic(new byte[4], ".png"));
    }
}
