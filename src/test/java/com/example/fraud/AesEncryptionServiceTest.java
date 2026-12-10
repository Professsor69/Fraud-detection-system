package com.example.fraud;

import com.example.fraud.security.AesEncryptionService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AesEncryptionServiceTest {

    private final AesEncryptionService aes = new AesEncryptionService("unit-test-aes-256-key-material");

    @Test
    void encryptAndDecryptRoundTripUsesRandomIv() {
        String plain = "4111-8821-9044-4242";
        String enc1 = aes.encrypt(plain);
        String enc2 = aes.encrypt(plain);

        assertNotNull(enc1);
        assertTrue(enc1.startsWith("ENC::"));
        assertNotEquals(plain, enc1);
        assertNotEquals(enc1, enc2, "Each AES-GCM encryption must use a fresh random IV");

        assertEquals(plain, aes.decrypt(enc1));
        assertEquals(plain, aes.decrypt(enc2));
    }

    @Test
    void tamperedCiphertextIsRejectedByGcmAuthTag() {
        String enc = aes.encrypt("ACC-4489-1024");
        char last = enc.charAt(enc.length() - 1);
        String tampered = enc.substring(0, enc.length() - 1) + (last == 'A' ? 'B' : 'A');

        assertThrows(IllegalStateException.class, () -> aes.decrypt(tampered));
    }
}
