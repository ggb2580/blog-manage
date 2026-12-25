package com.blog.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdminAccessControllerTest {

    @Test
    void escapeCsvProtectsAgainstFormulaInjection() {
        assertEquals("'=cmd|calc", AdminAccessController.escapeCsv("=cmd|calc"));
        assertEquals("'+123", AdminAccessController.escapeCsv("+123"));
        assertEquals("\"a,b\"", AdminAccessController.escapeCsv("a,b"));
        assertEquals("\"say \"\"hi\"\"\"", AdminAccessController.escapeCsv("say \"hi\""));
        assertEquals("", AdminAccessController.escapeCsv(null));
        assertEquals("normal", AdminAccessController.escapeCsv("normal"));
    }
}
