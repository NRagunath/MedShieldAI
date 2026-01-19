package com.medshield.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EncryptionServiceTest {

    private EncryptionService encryptionService;

    @BeforeEach
    void setUp() {
        encryptionService = new EncryptionService();
        // Set a test encryption key using reflection
        org.springframework.test.util.ReflectionTestUtils.setField(
                encryptionService,
                "masterKey",
                "test-master-key-for-encryption-testing-purposes-minimum-32-chars");
    }

    @Test
    void testEncrypt_Success() {
        // Given
        String plaintext = "Sensitive medical data";

        // When
        String encrypted = encryptionService.encrypt(plaintext);

        // Then
        assertNotNull(encrypted);
        assertNotEquals(plaintext, encrypted);
        assertTrue(encrypted.length() > plaintext.length());
    }

    @Test
    void testDecrypt_Success() {
        // Given
        String plaintext = "Sensitive medical data";
        String encrypted = encryptionService.encrypt(plaintext);

        // When
        String decrypted = encryptionService.decrypt(encrypted);

        // Then
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testEncryptDecrypt_EmptyString() {
        // Given
        String plaintext = "";

        // When
        String encrypted = encryptionService.encrypt(plaintext);
        String decrypted = encryptionService.decrypt(encrypted);

        // Then
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testEncryptDecrypt_NullString() {
        // Given
        String plaintext = null;

        // When
        String encrypted = encryptionService.encrypt(plaintext);
        String decrypted = encryptionService.decrypt(encrypted);

        // Then
        assertNull(decrypted);
    }

    @Test
    void testEncryptDecrypt_LongString() {
        // Given
        String plaintext = "This is a very long medical record containing patient history, " +
                "diagnoses, treatments, medications, allergies, and other sensitive health information " +
                "that needs to be encrypted for HIPAA compliance and data protection.";

        // When
        String encrypted = encryptionService.encrypt(plaintext);
        String decrypted = encryptionService.decrypt(encrypted);

        // Then
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testEncryptDecrypt_SpecialCharacters() {
        // Given
        String plaintext = "Special chars: !@#$%^&*()_+-=[]{}|;':\",./<>?";

        // When
        String encrypted = encryptionService.encrypt(plaintext);
        String decrypted = encryptionService.decrypt(encrypted);

        // Then
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testEncryptDecrypt_Unicode() {
        // Given
        String plaintext = "Unicode: 你好世界 مرحبا العالم Здравствуй мир";

        // When
        String encrypted = encryptionService.encrypt(plaintext);
        String decrypted = encryptionService.decrypt(encrypted);

        // Then
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testEncrypt_DifferentOutputEachTime() {
        // Given
        String plaintext = "Same plaintext";

        // When
        String encrypted1 = encryptionService.encrypt(plaintext);
        String encrypted2 = encryptionService.encrypt(plaintext);

        // Then
        assertNotEquals(encrypted1, encrypted2); // Different due to random IV and salt
    }

    @Test
    void testEncryptMedicalData_Success() {
        // Given
        String medicalData = "{\"diagnosis\": \"Hypertension\", \"medication\": \"Lisinopril\"}";

        // When
        String encrypted = encryptionService.encryptMedicalData(medicalData);
        String decrypted = encryptionService.decryptMedicalData(encrypted);

        // Then
        assertEquals(medicalData, decrypted);
    }

    @Test
    void testDecrypt_InvalidCiphertext_ThrowsException() {
        // Given
        String invalidCiphertext = "invalid-base64-data";

        // When/Then
        assertThrows(RuntimeException.class, () -> {
            encryptionService.decrypt(invalidCiphertext);
        });
    }
}
