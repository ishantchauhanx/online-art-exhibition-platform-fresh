package com.artexhibit.util;

import org.junit.Test;

import static org.junit.Assert.*;

public class PasswordUtilTest {

    @Test
    public void hashVerifiesPasswordWithoutStoringPlaintext() {
        String password = "safe-example-password";
        String hash = PasswordUtil.hash(password);

        assertNotEquals(password, hash);
        assertTrue(PasswordUtil.isBcryptHash(hash));
        assertTrue(PasswordUtil.matches(password, hash));
        assertFalse(PasswordUtil.matches("wrong-password", hash));
    }

    @Test
    public void rejectsMalformedHashesAndPasswordsBeyondBcryptLimit() {
        assertFalse(PasswordUtil.matches("password", "not-a-bcrypt-hash"));
        assertFalse(PasswordUtil.matches("x".repeat(73), PasswordUtil.hash("short-password")));
    }
}
