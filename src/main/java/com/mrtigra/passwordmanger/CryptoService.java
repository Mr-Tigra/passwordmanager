package com.mrtigra.passwordmanger;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

/**
 * Предоставляет криптографические услуги для приложения менеджера паролей.
 * Обрабатывает генерацию ключей, шифрование/дешифрование данных и мастер-ключей с использованием AES/GCM и PBKDF2.
 */
public class CryptoService {
    private static final Logger logger = LogManager.getLogger(CryptoService.class);

    private static final String KEY_ALGORITHM = "AES";
    private static final String CIPHER_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 16;
    private static final int GCM_IV_LENGTH = 12;
    private static final String PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int PBKDF2_ITERATIONS = 100000;
    private static final int KEY_LENGTH = 256;

    /**
     * Генерирует случайный мастер-ключ (32 байта = 256 бит).
     *
     * @return Массив байтов, содержащий случайно сгенерированный мастер-ключ.
     */
    public static byte[] generateMasterKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return key;
    }

    /**
     * Шифрует данные (например, строку JSON) с использованием предоставленного мастер-ключа и AES/GCM.
     * Вектор инициализации (IV) добавляется перед зашифрованным текстом, а результат кодируется в Base64.
     *
     * @param plaintext  Строка открытого текста для шифрования.
     * @param masterKey  Мастер-ключ, используемый для шифрования.
     * @return Кодированная строка Base64, содержащая IV и зашифрованный текст.
     * @throws RuntimeException если шифрование не удалось из-за внутреннего исключения.
     */
    public static String encryptWithMasterKey(String plaintext, byte[] masterKey) {
        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            new SecureRandom().nextBytes(iv);

            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
            SecretKeySpec keySpec = new SecretKeySpec(masterKey, KEY_ALGORITHM);
            GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH * 8, iv);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec);

            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(java.nio.charset.StandardCharsets.UTF_8));

            ByteBuffer buffer = ByteBuffer.allocate(iv.length + ciphertext.length);
            buffer.put(iv);
            buffer.put(ciphertext);
            return Base64.getEncoder().encodeToString(buffer.array());
        } catch (Exception e) {
            logger.error("Не удалось зашифровать с мастер-ключом", e);
            throw new RuntimeException("Шифрование не удалось", e);
        }
    }

    /**
     * Расшифровывает данные с использованием предоставленного мастер-ключа и AES/GCM.
     * Ожидает, что входная строка будет закодирована в Base64 и содержать IV, за которым следует зашифрованный текст.
     *
     * @param encryptedData Кодированная строка Base64, содержащая IV и зашифрованный текст.
     * @param masterKey     Мастер-ключ, используемый для расшифровки.
     * @return Расшифрованная строка открытого текста.
     * @throws RuntimeException если расшифровка не удалась из-за внутреннего исключения или неверного формата данных.
     */
    public static String decryptWithMasterKey(String encryptedData, byte[] masterKey) {
        try {
            byte[] data = Base64.getDecoder().decode(encryptedData);
            if (data.length < GCM_IV_LENGTH) {
                throw new IllegalArgumentException("Неверные зашифрованные данные");
            }

            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] ciphertext = new byte[data.length - GCM_IV_LENGTH];
            System.arraycopy(data, 0, iv, 0, GCM_IV_LENGTH);
            System.arraycopy(data, GCM_IV_LENGTH, ciphertext, 0, ciphertext.length);

            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
            SecretKeySpec keySpec = new SecretKeySpec(masterKey, KEY_ALGORITHM);
            GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH * 8, iv);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec);

            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            logger.error("Не удалось расшифровать с мастер-ключом", e);
            throw new RuntimeException("Расшифровка не удалась", e);
        }
    }

    /**
     * Шифрует мастер-ключ с использованием ключа, полученного из пароля пользователя и соли через PBKDF2.
     * Результирующий зашифрованный мастер-ключ затем шифруется снова с использованием {@link #encryptWithMasterKey(String, byte[])}
     * с производным ключом, действующим как "мастер-ключ" для этого внутреннего шифрования.
     * Окончательный результат кодируется в Base64.
     *
     * @param masterKey Мастер-ключ для шифрования.
     * @param password  Пароль пользователя, используемый для получения ключа шифрования.
     * @param salt      Соль, используемая при выводе PBKDF2.
     * @return Кодированная строка Base64 зашифрованного дважды мастер-ключа.
     * @throws RuntimeException если шифрование ключа не удалось из-за внутреннего исключения.
     */
    public static String encryptMasterKey(byte[] masterKey, String password, byte[] salt) {
        try {
            byte[] keyFromPassword = deriveKey(password, salt, KEY_LENGTH);
            return encryptWithMasterKey(Base64.getEncoder().encodeToString(masterKey), keyFromPassword);
        } catch (Exception e) {
            logger.error("Не удалось зашифровать мастер-ключ с помощью пароля", e);
            throw new RuntimeException("Шифрование ключа не удалось", e);
        }
    }

    /**
     * Расшифровывает мастер-ключ с использованием ключа, полученного из пароля пользователя и соли через PBKDF2.
     * Сначала он расшифровывает {@code encryptedMasterKey} с использованием производного ключа (обратное действие внутреннему шифрованию,
     * выполненному в {@link #encryptMasterKey(byte[], String, byte[])}). Затем он декодирует результат из Base64
     * для получения исходных байтов мастер-ключа.
     *
     * @param encryptedMasterKey Кодированная строка Base64 зашифрованного дважды мастер-ключа.
     * @param password           Пароль пользователя, используемый для получения ключа расшифровки.
     * @param salt               Соль, используемая при выводе PBKDF2.
     * @return Расшифрованный мастер-ключ в виде массива байтов.
     * @throws RuntimeException если расшифровка ключа не удалась из-за внутреннего исключения.
     */
    public static byte[] decryptMasterKey(String encryptedMasterKey, String password, byte[] salt) {
        try {
            byte[] keyFromPassword = deriveKey(password, salt, KEY_LENGTH);
            String masterKeyB64 = decryptWithMasterKey(encryptedMasterKey, keyFromPassword);
            return Base64.getDecoder().decode(masterKeyB64);
        } catch (Exception e) {
            logger.error("Не удалось расшифровать мастер-ключ с помощью пароля", e);
            throw new RuntimeException("Расшифровка ключа не удалась", e);
        }
    }

    /**
     * Получает криптографический ключ из пароля и соли с использованием PBKDF2.
     *
     * @param password  Строка пароля.
     * @param salt      Байты соли.
     * @param keyLength Желаемая длина производного ключа в битах.
     * @return Производный ключ в виде массива байтов.
     * @throws NoSuchAlgorithmException если алгоритм PBKDF2 недоступен.
     * @throws InvalidKeySpecException  если предоставленная спецификация ключа недействительна.
     */
    private static byte[] deriveKey(String password, byte[] salt, int keyLength) throws NoSuchAlgorithmException, InvalidKeySpecException {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, keyLength);
        SecretKeyFactory factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM);
        return factory.generateSecret(spec).getEncoded();
    }
}