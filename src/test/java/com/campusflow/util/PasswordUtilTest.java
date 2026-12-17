package com.campusflow.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    void generatesSaltedPbkdf2HashesAndVerifiesPasswords() {
        String hash1 = PasswordUtil.hash("StrongPass!1");
        String hash2 = PasswordUtil.hash("StrongPass!1");

        assertTrue(hash1.startsWith("pbkdf2$"));
        assertNotEquals(hash1, hash2);
        assertTrue(PasswordUtil.verify("StrongPass!1", hash1));
        assertTrue(PasswordUtil.verify("StrongPass!1", hash2));
        assertFalse(PasswordUtil.verify("WrongPass", hash1));
        assertFalse(PasswordUtil.verify("StrongPass!1", "not-a-valid-hash"));
    }
}
