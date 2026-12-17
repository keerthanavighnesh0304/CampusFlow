package com.campusflow;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainArgsTest {

    @Test
    void detectsConsoleFlagSafely() {
        assertFalse(Main.isConsoleMode(null));
        assertFalse(Main.isConsoleMode(new String[0]));
        assertFalse(Main.isConsoleMode(new String[]{"--gui"}));
        assertTrue(Main.isConsoleMode(new String[]{"--console"}));
        assertTrue(Main.isConsoleMode(new String[]{"--other", "--CONSOLE"}));
    }
}
