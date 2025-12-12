// src/test/java/com/mrtigra/passwordmanger/CryptoServiceTest.java
package com.mrtigra.passwordmanger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import static org.junit.jupiter.api.Assertions.*;

class CryptoServiceTest {

    @Test
    @DisplayName("Тест шифрования/дешифрования мастер-ключа через CryptoService")
    void testMasterKeyEncryptionDecryption() throws Exception {
        byte[] originalMasterKey = CryptoService.generateMasterKey();
        String password = "MySecurePassword123!";
        byte[] salt = new byte[32]; // Соль для PBKDF2
        new SecureRandom().nextBytes(salt);

        // Шифрование мастер-ключа
        String encryptedMasterKey = CryptoService.encryptMasterKey(originalMasterKey, password, salt);
        assertNotNull(encryptedMasterKey, "Зашифрованный мастер-ключ не должен быть null");

        // Дешифрование мастер-ключа
        byte[] decryptedMasterKey = CryptoService.decryptMasterKey(encryptedMasterKey, password, salt);
        assertArrayEquals(originalMasterKey, decryptedMasterKey, "Дешифрованный мастер-ключ должен совпадать с оригинальным");
    }

    @Test
    @DisplayName("Тест BASE64 кодирования/декодирования через EncryptionService")
    void testBase64EncodingDecoding() {
        String original = "This needs to be encoded!";
        String encoded = EncryptionService.encryptBase64(original);
        String decoded = EncryptionService.decryptBase64(encoded);
        assertEquals(original, decoded, "Декодированная строка должна совпадать с оригиналом");
    }


    @Test
    @DisplayName("Тест MD5 хэширования через EncryptionService")
    void testMD5Hashing() {
        String input = "password123";
        String expectedHash = "482c811da5d5b4bc6d497ffa98491e38"; // Правильное значение MD5 для "password123"
        String actualHash = EncryptionService.encryptMd5(input);
        assertEquals(expectedHash, actualHash, "Хэш MD5 должен совпадать с ожидаемым значением");
    }

    @Test
    @DisplayName("Тест SHA-256 хэширования через EncryptionService")
    void testSHA256Hashing() {
        String input = "password123";
        String expectedHash = "ef92b778bafe771e89245b89ecbc08a44a4e166c06659911881f383d4473e94f"; // Правильное значение SHA-256
        String actualHash = EncryptionService.encryptSha256(input);
        assertEquals(expectedHash, actualHash, "Хэш SHA-256 должен совпадать с ожидаемым значением");
    }

    @Test
    @DisplayName("Тест шифрования с солью через EncryptionService")
    void testEncryptionWithSalt() {
        String password = "mypassword";
        String salt = "randomsalt123";
        String original = password + salt;

        String encoded = EncryptionService.encryptWithSalt(password, salt);
        String decoded = EncryptionService.decryptWithSalt(encoded, salt);

        assertEquals(password, decoded, "После расшифровки с солью должен восстановиться исходный пароль");
    }

    @Test
    @DisplayName("Тест SHA-1 хэширования через EncryptionService")
    void testSHA1Hashing() {
        String input = "password123";
        // Правильное значение SHA-1 для "password123"
        String expectedHash = "cbfdac6008f9cab4083784cbd1874f76618d2a97";
        String actualHash = EncryptionService.encryptSha1(input);
        assertEquals(expectedHash, actualHash, "Хэш SHA-1 должен совпадать с ожидаемым значением");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "simple", "longer string with spaces and symbols!@#$%"})
    @DisplayName("Тест BASE64 кодирования/декодирования через EncryptionService с различными строками")
    void testBase64EncodingDecodingWithDifferentInputs(String input) {
        String encoded = EncryptionService.encryptBase64(input);
        String decoded = EncryptionService.decryptBase64(encoded);

        assertEquals(input, decoded, "Декодированная строка должна совпадать с входной для строки: " + input);
    }
}