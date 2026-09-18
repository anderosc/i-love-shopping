package com.backend.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SensitiveDataCryptoTest {
    @Test
    void encryptsAndDecryptsRoundTrip() {
        String plaintext = "customer@example.com";

        String encrypted = SensitiveDataCrypto.encrypt(plaintext);

        assertNotEquals(plaintext, encrypted);
        assertTrue(SensitiveDataCrypto.isEncrypted(encrypted));
        assertEquals(plaintext, SensitiveDataCrypto.decrypt(encrypted));
    }

    @Test
    void leavesBlankValuesUntouched() {
        assertFalse(SensitiveDataCrypto.isEncrypted(null));
        assertFalse(SensitiveDataCrypto.isEncrypted(""));
        assertEquals("", SensitiveDataCrypto.encrypt(""));
        assertEquals(null, SensitiveDataCrypto.decrypt(null));
    }
}
