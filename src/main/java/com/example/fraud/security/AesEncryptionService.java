package com.example.fraud.security;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Provides authenticated AES-256-GCM encryption for sensitive financial fields
 * stored at rest in MySQL/H2 via JPA AttributeConverters.
 */
@Service
public class AesEncryptionService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;
    private static final String PREFIX = "ENC::";

    private static volatile AesEncryptionService instance;

    private final SecretKey secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public AesEncryptionService(
            @Value("${app.security.aes-key:dev-fraud-shield-aes-256-secret-key!}") String rawKey) {
        this.secretKey = deriveAes256Key(rawKey);
    }

    @PostConstruct
    void initStaticBridge() {
        instance = this;
    }

    public static AesEncryptionService getInstance() {
        if (instance == null) {
            synchronized (AesEncryptionService.class) {
                if (instance == null) {
                    instance = new AesEncryptionService("dev-fraud-shield-aes-256-secret-key!");
                }
            }
        }
        return instance;
    }

    public String encrypt(String plaintext) {
        if (plaintext == null) {
            return null;
        }
        if (plaintext.startsWith(PREFIX)) {
            return plaintext;
        }
        try {
            byte[] iv = new byte[IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            byte[] cipherText = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            ByteBuffer buffer = ByteBuffer.allocate(iv.length + cipherText.length);
            buffer.put(iv);
            buffer.put(cipherText);

            return PREFIX + Base64.getEncoder().encodeToString(buffer.array());
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to AES-256-GCM encrypt financial attribute", ex);
        }
    }

    public String decrypt(String dbValue) {
        if (dbValue == null) {
            return null;
        }
        if (!dbValue.startsWith(PREFIX)) {
            return dbValue;
        }
        try {
            byte[] payload = Base64.getDecoder().decode(dbValue.substring(PREFIX.length()));
            ByteBuffer buffer = ByteBuffer.wrap(payload);

            byte[] iv = new byte[IV_LENGTH_BYTES];
            buffer.get(iv);
            byte[] cipherText = new byte[buffer.remaining()];
            buffer.get(cipherText);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            byte[] plainBytes = cipher.doFinal(cipherText);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to AES-256-GCM decrypt financial attribute", ex);
        }
    }

    public static String maskSensitive(String value) {
        if (value == null || value.isBlank()) {
            return "****";
        }
        String digits = value.replaceAll("\\s+", "");
        if (digits.length() <= 4) {
            return "****";
        }
        return "****-****-" + digits.substring(digits.length() - 4);
    }

    private static SecretKey deriveAes256Key(String rawKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] keyBytes = digest.digest(rawKey.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(keyBytes, "AES");
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to derive AES-256 key", ex);
        }
    }
}
