package com.mrtigra.passwordmanger;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * Предоставляет различные методы шифрования, хеширования и кодирования для паролей и данных.
 * Включает обратимые методы (например, Base64, Feistel) и необратимые функции хеширования (например, MD5, SHA-1, SHA-256),
 * как с солью, так и без нее.
 */
public class EncryptionService {

    private static final Logger logger = LogManager.getLogger(EncryptionService.class);
    /**
     * Кодирует строку пароля с использованием Base64 кодирования.
     * Это обратимое кодирование, а не шифрование.
     *
     * @param password Строка пароля для кодирования.
     * @return Кодированная строка Base64.
     */
    public static String encryptBase64(String password) {
        return Base64.getEncoder().encodeToString(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /**
     * Декодирует закодированную Base64 строку пароля.
     *
     * @param encodedPassword Кодированная строка Base64 для декодирования.
     * @return Декодированная строка пароля.
     */
    public static String decryptBase64(String encodedPassword) {
        return new String(Base64.getDecoder().decode(encodedPassword), java.nio.charset.StandardCharsets.UTF_8);
    }


    /**
     * Вычисляет MD5 хеш строки пароля.
     * MD5 - односторонняя функция хеширования, то есть невозможно восстановить исходный пароль.
     *
     * @param password Строка пароля для хеширования.
     * @return MD5 хеш в виде шестнадцатеричной строки или пустая строка, если алгоритм недоступен.
     */
    public static String encryptMd5(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hashBytes = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            logger.error("Алгоритм MD5 недоступен: {}", e.getMessage(), e);
            return "";
        }
    }

    /**
     * Вычисляет SHA-1 хеш строки пароля.
     * SHA-1 - односторонняя функция хеширования, то есть невозможно восстановить исходный пароль.
     *
     * @param password Строка пароля для хеширования.
     * @return SHA-1 хеш в виде шестнадцатеричной строки или пустая строка, если алгоритм недоступен.
     */
    public static String encryptSha1(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] hashBytes = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            logger.error("Алгоритм SHA-1 недоступен: {}", e.getMessage(), e);
            return "";
        }
    }

    /**
     * Вычисляет SHA-256 хеш строки пароля.
     * SHA-256 - односторонняя функция хеширования, то есть невозможно восстановить исходный пароль.
     *
     * @param password Строка пароля для хеширования.
     * @return SHA-256 хеш в виде шестнадцатеричной строки или пустая строка, если алгоритм недоступен.
     */
    public static String encryptSha256(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            logger.error("Алгоритм SHA-256 недоступен: {}", e.getMessage(), e);
            return "";
        }
    }

    /**
     * Шифрует строку пароля с использованием простого шифра Фейстеля.
     * Это обратимый метод шифрования.
     *
     * @param password Строка пароля для шифрования.
     * @param key      Ключ, используемый для шифрования.
     * @return Закодированная строка Base64 зашифрованной строки.
     */
    public static String encryptFeistel(String password, String key) {
        byte[] data = password.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] keyBytes = key.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] encryptedData = feistelCipher(data, keyBytes, true);
        return Base64.getEncoder().encodeToString(encryptedData);
    }

    /**
     * Расшифровывает строку пароля, зашифрованную шифром Фейстеля.
     * Это обратная операция {@link #encryptFeistel(String, String)}.
     *
     * @param encryptedPassword Кодированная строка Base64 зашифрованной строки пароля.
     * @param key               Ключ, используемый для расшифровки.
     * @return Расшифрованная строка пароля.
     */
    public static String decryptFeistel(String encryptedPassword, String key) {
        byte[] data = Base64.getDecoder().decode(encryptedPassword);
        byte[] keyBytes = key.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] decryptedData = feistelCipher(data, keyBytes, false);
        String result = new String(decryptedData, java.nio.charset.StandardCharsets.UTF_8);
        if (result.length() > 0 && result.charAt(result.length() - 1) == '\0') {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    /**
     * Кодирует строку пароля с солью с использованием Base64.
     * Соль добавляется к паролю перед кодированием, делая результат уникальным
     * даже для одинаковых паролей. Это обратимо.
     *
     * @param password Исходная строка пароля.
     * @param salt     Строка соли для добавления.
     * @return Кодированная строка Base64 строки пароля с солью.
     */
    public static String encryptWithSalt(String password, String salt) {
        String saltedPassword = password + salt;
        return Base64.getEncoder().encodeToString(saltedPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /**
     * Декодирует строку пароля, которая была закодирована с солью с использованием Base64.
     * Это обратная операция {@link #encryptWithSalt(String, String)}.
     *
     * @param encryptedPassword Кодированная строка Base64 строки пароля с солью.
     * @param salt              Строка соли, которая была добавлена.
     * @return Исходная строка пароля.
     * @throws IllegalArgumentException если соль не найдена в конце расшифрованной строки.
     */
    public static String decryptWithSalt(String encryptedPassword, String salt) {
        String saltedPasswordDecoded = new String(Base64.getDecoder().decode(encryptedPassword), java.nio.charset.StandardCharsets.UTF_8);
        if (saltedPasswordDecoded.endsWith(salt)) {
            return saltedPasswordDecoded.substring(0, saltedPasswordDecoded.length() - salt.length());
        } else {
            throw new IllegalArgumentException("Соль не найдена в расшифрованной строке.");
        }
    }

    /**
     * Вычисляет MD5 хеш строки пароля, объединенной с солью.
     * Это односторонняя функция хеширования, то есть невозможно восстановить исходный пароль.
     *
     * @param password Строка пароля.
     * @param salt     Строка соли для добавления перед хешированием.
     * @return MD5 хеш строки пароля с солью в виде шестнадцатеричной строки.
     */
    public static String encryptMd5WithSalt(String password, String salt) {
        return encryptMd5(password + salt);
    }

    /**
     * Вычисляет SHA-1 хеш строки пароля, объединенной с солью.
     * Это односторонняя функция хеширования, то есть невозможно восстановить исходный пароль.
     *
     * @param password Строка пароля.
     * @param salt     Строка соли для добавления перед хешированием.
     * @return SHA-1 хеш строки пароля с солью в виде шестнадцатеричной строки.
     */
    public static String encryptSha1WithSalt(String password, String salt) {
        return encryptSha1(password + salt);
    }

    /**
     * Вычисляет SHA-256 хеш строки пароля, объединенной с солью.
     * Это односторонняя функция хеширования, то есть невозможно восстановить исходный пароль.
     *
     * @param password Строка пароля.
     * @param salt     Строка соли для добавления перед хешированием.
     * @return SHA-256 хеш строки пароля с солью в виде шестнадцатеричной строки.
     */
    public static String encryptSha256WithSalt(String password, String salt) {
        return encryptSha256(password + salt);
    }

    /**
     * Шифрует строку пароля с использованием указанного типа шифрования.
     *
     * @param password         Строка пароля для шифрования или обработки.
     * @param encryptionType   Тип шифрования/хеширования для использования (например, "BASE64", "MD5", "FEISTEL").
     * @param key              Ключ для использования (актуально для алгоритмов типа "FEISTEL").
     * @param salt             Соль для использования (актуально для алгоритмов типа "WITH_SALT", "MD5_WITH_SALT").
     * @param isPlainText      Если true, пароль возвращается как обычный текст без обработки.
     * @return Обработанная строка пароля (зашифрованная, хешированная или обычный текст).
     * @throws IllegalArgumentException если предоставлен неизвестный тип шифрования.
     */
    public static String encrypt(String password, String encryptionType, String key, String salt, boolean isPlainText) {
        if (isPlainText) {
            return password;
        }
        switch (encryptionType) {
            case "BASE64":
                return encryptBase64(password);
            case "MD5":
                return encryptMd5(password);
            case "SHA1":
                return encryptSha1(password);
            case "SHA256":
                return encryptSha256(password);
            case "FEISTEL":
                return encryptFeistel(password, key);
            case "WITH_SALT":
                return encryptWithSalt(password, salt);
            case "MD5_WITH_SALT":
                return encryptMd5WithSalt(password, salt);
            case "SHA1_WITH_SALT":
                return encryptSha1WithSalt(password, salt);
            case "SHA256_WITH_SALT":
                return encryptSha256WithSalt(password, salt);
            case "PLAIN_TEXT":
                return password;
            default:
                throw new IllegalArgumentException("Неизвестный тип шифрования: " + encryptionType);
        }
    }

    /**
     * Расшифровывает строку пароля на основе указанного типа шифрования, использованного при шифровании.
     * Примечание: Необратимые функции хеширования (MD5, SHA-1, SHA-256, *_WITH_SALT) возвращают исходное значение хеша.
     *
     * @param encryptedPassword Зашифрованная или обработанная строка пароля.
     * @param encryptionType    Тип шифрования/хеширования, который был использован.
     * @param key               Ключ, использованный при шифровании (актуально для "FEISTEL").
     * @param salt              Соль, использованная при шифровании (актуально для "WITH_SALT").
     * @param isPlainText       Если true, encryptedPassword возвращается как обычный текст без обработки.
     * @return Расшифрованная строка пароля или исходное значение хеша, если тип был необратимым.
     * @throws IllegalArgumentException если предоставлен неизвестный тип шифрования для расшифровки.
     */
    public static String decrypt(String encryptedPassword, String encryptionType, String key, String salt, boolean isPlainText) {
        if (isPlainText) {
            return encryptedPassword;
        }
        switch (encryptionType) {
            case "BASE64":
                return decryptBase64(encryptedPassword);
            case "FEISTEL":
                return decryptFeistel(encryptedPassword, key);
            case "WITH_SALT":
                return decryptWithSalt(encryptedPassword, salt);
            case "MD5":
            case "SHA1":
            case "SHA256":
            case "MD5_WITH_SALT":
            case "SHA1_WITH_SALT":
            case "SHA256_WITH_SALT":
                return encryptedPassword;
            case "PLAIN_TEXT":
                return encryptedPassword;
            default:
                throw new IllegalArgumentException("Неизвестный тип шифрования для расшифровки: " + encryptionType);
        }
    }

    /**
     * Выполняет основную операцию шифра Фейстеля над массивами байтов.
     *
     * @param input   Входной массив байтов для шифрования или расшифровки.
     * @param key     Ключ, используемый для операции.
     * @param encrypt True для шифрования, false для расшифровки.
     * @return Результирующий массив байтов после операции Фейстеля.
     */
    public static byte[] feistelCipher(byte[] input, byte[] key, boolean encrypt) {
        if (input.length % 2 != 0) {
            byte[] padded = new byte[input.length + 1];
            System.arraycopy(input, 0, padded, 0, input.length);
            input = padded;
        }
        int halfLength = input.length / 2;
        byte[] left = new byte[halfLength];
        byte[] right = new byte[halfLength];
        System.arraycopy(input, 0, left, 0, halfLength);
        System.arraycopy(input, 0, right, 0, halfLength);

        if (encrypt) {
            byte[] temp = right.clone();
            right = xorBytes(left, feistelFunction(right, key));
            left = temp;
        } else {
            byte[] temp = left.clone();
            left = xorBytes(right, feistelFunction(left, key));
            right = temp;
        }
        byte[] result = new byte[input.length];
        System.arraycopy(left, 0, result, 0, halfLength);
        System.arraycopy(right, 0, result, halfLength, halfLength);
        return result;
    }

    /**
     * Простая функция, используемая внутри шифра Фейстеля.
     *
     * @param halfData Одна половина блока данных.
     * @param key      Ключ.
     * @return Результат применения функции к данным и ключу.
     */
    public static byte[] feistelFunction(byte[] halfData, byte[] key) {
        byte[] output = new byte[halfData.length];
        for (int i = 0; i < halfData.length; i++) {
            output[i] = (byte) (halfData[i] ^ key[i % key.length]);
        }
        return output;
    }

    /**
     * Выполняет операцию XOR над двумя массивами байтов.
     *
     * @param a Первый массив байтов.
     * @param b Второй массив байтов.
     * @return Результат a XOR b.
     */
    public static byte[] xorBytes(byte[] a, byte[] b) {
        byte[] result = new byte[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = (byte) (a[i] ^ b[i % b.length]);
        }
        return result;
    }
}