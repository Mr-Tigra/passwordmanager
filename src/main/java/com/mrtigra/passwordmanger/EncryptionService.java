package com.mrtigra.passwordmanger;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * Provides various encryption, hashing, and encoding methods for passwords and data.
 * Includes reversible methods (like Base64, Feistel) and irreversible hash functions (like MD5, SHA-1, SHA-256),
 * both with and without salt.
 */
public class EncryptionService {

    private static final Logger logger = LogManager.getLogger(EncryptionService.class);

    // --- 1. Base64 ---
    /**
     * Encodes a password string using Base64 encoding.
     * This is a reversible encoding, not encryption.
     *
     * @param password The password string to encode.
     * @return The Base64 encoded string.
     */
    public static String encryptBase64(String password) {
        return Base64.getEncoder().encodeToString(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /**
     * Decodes a Base64 encoded password string.
     *
     * @param encodedPassword The Base64 encoded string to decode.
     * @return The decoded password string.
     */
    public static String decryptBase64(String encodedPassword) {
        return new String(Base64.getDecoder().decode(encodedPassword), java.nio.charset.StandardCharsets.UTF_8);
    }

    // --- 2. MD5 ---
    /**
     * Calculates the MD5 hash of a password string.
     * MD5 is a one-way hash function, meaning it cannot be reversed to obtain the original password.
     *
     * @param password The password string to hash.
     * @return The MD5 hash as a hexadecimal string, or an empty string if the algorithm is unavailable.
     */
    public static String encryptMd5(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hashBytes = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            // Convert bytes to hexadecimal string
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            logger.error("MD5 algorithm not available: {}", e.getMessage(), e);
            return "";
        }
    }

    // --- 3. SHA-1 ---
    /**
     * Calculates the SHA-1 hash of a password string.
     * SHA-1 is a one-way hash function, meaning it cannot be reversed to obtain the original password.
     *
     * @param password The password string to hash.
     * @return The SHA-1 hash as a hexadecimal string, or an empty string if the algorithm is unavailable.
     */
    public static String encryptSha1(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] hashBytes = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            // Convert bytes to hexadecimal string
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            logger.error("SHA-1 algorithm not available: {}", e.getMessage(), e);
            return "";
        }
    }

    // --- 4. SHA-256 ---
    /**
     * Calculates the SHA-256 hash of a password string.
     * SHA-256 is a one-way hash function, meaning it cannot be reversed to obtain the original password.
     *
     * @param password The password string to hash.
     * @return The SHA-256 hash as a hexadecimal string, or an empty string if the algorithm is unavailable.
     */
    public static String encryptSha256(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            // Convert bytes to hexadecimal string
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            logger.error("SHA-256 algorithm not available: {}", e.getMessage(), e);
            return "";
        }
    }

    // --- 5. Feistel Cipher ---
    /**
     * Encrypts a password string using a simple Feistel cipher.
     * This is a reversible encryption method.
     *
     * @param password The password string to encrypt.
     * @param key      The key used for encryption.
     * @return The Base64 encoded encrypted string.
     */
    public static String encryptFeistel(String password, String key) {
        byte[] data = password.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] keyBytes = key.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] encryptedData = feistelCipher(data, keyBytes, true); // true means encryption
        return Base64.getEncoder().encodeToString(encryptedData);
    }

    /**
     * Decrypts a password string encrypted with the Feistel cipher.
     * This is the reverse operation of {@link #encryptFeistel(String, String)}.
     *
     * @param encryptedPassword The Base64 encoded encrypted password string.
     * @param key               The key used for decryption.
     * @return The decrypted password string.
     */
    public static String decryptFeistel(String encryptedPassword, String key) {
        byte[] data = Base64.getDecoder().decode(encryptedPassword);
        byte[] keyBytes = key.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] decryptedData = feistelCipher(data, keyBytes, false); // false means decryption
        String result = new String(decryptedData, java.nio.charset.StandardCharsets.UTF_8);

        // Trim the last byte if it is 0 (added for padding in encryptFeistel)
        if (result.length() > 0 && result.charAt(result.length() - 1) == '\0') {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    // --- 6. With Salt (Base64 + Salt) ---
    /**
     * Encodes a password string with salt using Base64.
     * The salt is appended to the password before encoding, making the result unique
     * even for identical passwords. This is reversible.
     *
     * @param password The original password string.
     * @param salt     The salt string to append.
     * @return The Base64 encoded string of the salted password.
     */
    public static String encryptWithSalt(String password, String salt) {
        String saltedPassword = password + salt;
        // Use Base64 for reversibility
        return Base64.getEncoder().encodeToString(saltedPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /**
     * Decodes a password string that was encoded with salt using Base64.
     * This is the reverse operation of {@link #encryptWithSalt(String, String)}.
     *
     * @param encryptedPassword The Base64 encoded salted password string.
     * @param salt              The salt string that was appended.
     * @return The original password string.
     * @throws IllegalArgumentException if the salt is not found at the end of the decrypted string.
     */
    public static String decryptWithSalt(String encryptedPassword, String salt) {
        String saltedPasswordDecoded = new String(Base64.getDecoder().decode(encryptedPassword), java.nio.charset.StandardCharsets.UTF_8);
        // Assume salt was appended to the end
        if (saltedPasswordDecoded.endsWith(salt)) {
            return saltedPasswordDecoded.substring(0, saltedPasswordDecoded.length() - salt.length());
        } else {
            throw new IllegalArgumentException("Salt not found in decrypted string.");
        }
    }

    // --- 7. Hashes with Salt ---
    /**
     * Calculates the MD5 hash of a password string concatenated with a salt.
     * This is a one-way hash function, meaning it cannot be reversed to obtain the original password.
     *
     * @param password The password string.
     * @param salt     The salt string to append before hashing.
     * @return The MD5 hash of the salted password as a hexadecimal string.
     */
    public static String encryptMd5WithSalt(String password, String salt) {
        return encryptMd5(password + salt);
    }

    /**
     * Calculates the SHA-1 hash of a password string concatenated with a salt.
     * This is a one-way hash function, meaning it cannot be reversed to obtain the original password.
     *
     * @param password The password string.
     * @param salt     The salt string to append before hashing.
     * @return The SHA-1 hash of the salted password as a hexadecimal string.
     */
    public static String encryptSha1WithSalt(String password, String salt) {
        return encryptSha1(password + salt);
    }

    /**
     * Calculates the SHA-256 hash of a password string concatenated with a salt.
     * This is a one-way hash function, meaning it cannot be reversed to obtain the original password.
     *
     * @param password The password string.
     * @param salt     The salt string to append before hashing.
     * @return The SHA-256 hash of the salted password as a hexadecimal string.
     */
    public static String encryptSha256WithSalt(String password, String salt) {
        return encryptSha256(password + salt);
    }

    // --- Generic Methods for Algorithm Selection ---
    /**
     * Encrypts a password string using the specified encryption type.
     *
     * @param password         The password string to encrypt or process.
     * @param encryptionType   The type of encryption/hashing to use (e.g., "BASE64", "MD5", "FEISTEL").
     * @param key              The key to use (relevant for algorithms like "FEISTEL").
     * @param salt             The salt to use (relevant for algorithms like "WITH_SALT", "MD5_WITH_SALT").
     * @param isPlainText      If true, the password is returned as plain text without processing.
     * @return The processed password string (encrypted, hashed, or plain text).
     * @throws IllegalArgumentException if an unknown encryption type is provided.
     */
    public static String encrypt(String password, String encryptionType, String key, String salt, boolean isPlainText) {
        if (isPlainText) {
            return password; // Store in plain text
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
            case "PLAIN_TEXT": // Added to handle new type
                return password;
            default:
                throw new IllegalArgumentException("Unknown encryption type: " + encryptionType);
        }
    }

    /**
     * Decrypts a password string based on the specified encryption type used during encryption.
     * Note: Irreversible hash functions (MD5, SHA-1, SHA-256, *_WITH_SALT) return the original hash value.
     *
     * @param encryptedPassword The encrypted or processed password string.
     * @param encryptionType    The type of encryption/hashing that was used.
     * @param key               The key used during encryption (relevant for "FEISTEL").
     * @param salt              The salt used during encryption (relevant for "WITH_SALT").
     * @param isPlainText       If true, the encryptedPassword is returned as plain text without processing.
     * @return The decrypted password string, or the original hash value if the type was irreversible.
     * @throws IllegalArgumentException if an unknown encryption type is provided for decryption.
     */
    public static String decrypt(String encryptedPassword, String encryptionType, String key, String salt, boolean isPlainText) {
        if (isPlainText) {
            return encryptedPassword; // Was stored in plain text
        }
        switch (encryptionType) {
            case "BASE64":
                return decryptBase64(encryptedPassword);
            case "FEISTEL":
                return decryptFeistel(encryptedPassword, key);
            case "WITH_SALT":
                return decryptWithSalt(encryptedPassword, salt);
            // MD5, SHA1, SHA256, *_WITH_SALT do not have a decrypt method
            case "MD5":
            case "SHA1":
            case "SHA256":
            case "MD5_WITH_SALT":
            case "SHA1_WITH_SALT":
            case "SHA256_WITH_SALT":
                // These types are irreversible. Return the hashed value.
                // The original password cannot be retrieved for these types.
                return encryptedPassword;
            case "PLAIN_TEXT": // Added to handle new type
                return encryptedPassword;
            default:
                throw new IllegalArgumentException("Unknown encryption type for decryption: " + encryptionType);
        }
    }

    // --- Internal Methods for Feistel Cipher ---
    /**
     * Performs the core Feistel cipher operation on byte arrays.
     *
     * @param input   The input byte array to encrypt or decrypt.
     * @param key     The key used for the operation.
     * @param encrypt True to encrypt, false to decrypt.
     * @return The resulting byte array after the Feistel operation.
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
     * A simple function used within the Feistel cipher.
     *
     * @param halfData One half of the data block.
     * @param key      The key.
     * @return The result of the function applied to the data and key.
     */
    public static byte[] feistelFunction(byte[] halfData, byte[] key) {
        byte[] output = new byte[halfData.length];
        for (int i = 0; i < halfData.length; i++) {
            output[i] = (byte) (halfData[i] ^ key[i % key.length]);
        }
        return output;
    }

    /**
     * Performs XOR operation on two byte arrays.
     *
     * @param a The first byte array.
     * @param b The second byte array.
     * @return The result of a XOR b.
     */
    public static byte[] xorBytes(byte[] a, byte[] b) {
        byte[] result = new byte[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = (byte) (a[i] ^ b[i % b.length]);
        }
        return result;
    }
}