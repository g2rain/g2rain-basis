package com.g2rain.basis.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BasisUtilsRandomKeyTest {

    @Test
    void randomKey_shouldMatchPrefixLengthAndBase62() {
        String key = BasisUtils.randomKey("fo_", 32);
        assertEquals(35, key.length());
        assertTrue(key.startsWith("fo_"));
        assertTrue(key.substring(3).matches("[0-9A-Za-z]{32}"));
    }
}
