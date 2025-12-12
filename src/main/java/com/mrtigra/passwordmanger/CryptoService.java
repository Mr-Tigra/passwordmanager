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
 * Provides cryptographic services for the password manager application.
 * Handles key generation, encryption/decryption of data and master keys using AES/GCM and PBKDF2.
 */
public class CryptoService {
    private static final Logger logger = LogManager.getLogger(CryptoService.class);

    private static final String KEY_ALGORITHM = "AES";
    private static final String CIPHER_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 16; // 128 bits
    private static final int GCM_IV_LENGTH = 12;  // 96 bits (рекомендуется для GCM)
    private static final String PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int PBKDF2_ITERATIONS = 100000;
    private static final int KEY_LENGTH = 256; // bits

    /**
     * Generates a random master key (32 bytes = 256 bits).
     *
     * @return A byte array containing the randomly generated master key.
     */
    public static byte[] generateMasterKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return key;
    }

    /**
     * Encrypts data (e.g., a JSON string) using the provided master key and AES/GCM.
     * The initialization vector (IV) is prepended to the ciphertext and the result is Base64 encoded.
     *
     * @param plaintext  The plaintext string to encrypt.
     * @param masterKey  The master key used for encryption.
     * @return The Base64 encoded string containing the IV and ciphertext.
     * @throws RuntimeException if encryption fails due to an underlying exception.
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

            // IV + шифротекст
            ByteBuffer buffer = ByteBuffer.allocate(iv.length + ciphertext.length);
            buffer.put(iv);
            buffer.put(ciphertext);
            return Base64.getEncoder().encodeToString(buffer.array());
        } catch (Exception e) {
            logger.error("Failed to encrypt with master key", e);
            throw new RuntimeException("Encryption failed", e);
        }
    }

    /**
     * Decrypts data using the provided master key and AES/GCM.
     * Expects the input string to be Base64 encoded and contain the IV followed by the ciphertext.
     *
     * @param encryptedData The Base64 encoded string containing the IV and ciphertext.
     * @param masterKey     The master key used for decryption.
     * @return The decrypted plaintext string.
     * @throws RuntimeException if decryption fails due to an underlying exception or invalid data format.
     */
    public static String decryptWithMasterKey(String encryptedData, byte[] masterKey) {
        try {
            byte[] data = Base64.getDecoder().decode(encryptedData);
            if (data.length < GCM_IV_LENGTH) {
                throw new IllegalArgumentException("Invalid encrypted data");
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
            logger.error("Failed to decrypt with master key", e);
            throw new RuntimeException("Decryption failed", e);
        }
    }

    /**
     * Encrypts the master key using a key derived from the user's password and salt via PBKDF2.
     * The resulting encrypted master key is then encrypted again using {@link #encryptWithMasterKey(String, byte[])}
     * with the derived key acting as the "master key" for this inner encryption.
     * The final result is Base64 encoded.
     *
     * @param masterKey The master key to encrypt.
     * @param password  The user's master password used to derive the encryption key.
     * @param salt      The salt used in the PBKDF2 derivation.
     * @return The Base64 encoded string of the double-encrypted master key.
     * @throws RuntimeException if key encryption fails due to an underlying exception.
     */
    public static String encryptMasterKey(byte[] masterKey, String password, byte[] salt) {
        try {
            byte[] keyFromPassword = deriveKey(password, salt, KEY_LENGTH);
            return encryptWithMasterKey(Base64.getEncoder().encodeToString(masterKey), keyFromPassword);
        } catch (Exception e) {
            logger.error("Failed to encrypt master key with password", e);
            throw new RuntimeException("Key encryption failed", e);
        }
    }

    /**
     * Decrypts the master key using a key derived from the user's password and salt via PBKDF2.
     * First, it decrypts the {@code encryptedMasterKey} using the derived key (the inverse of the inner encryption
     * performed in {@link #encryptMasterKey(byte[], String, byte[])}). Then, it decodes the result from Base64
     * to retrieve the original master key bytes.
     *
     * @param encryptedMasterKey The Base64 encoded string of the double-encrypted master key.
     * @param password           The user's master password used to derive the decryption key.
     * @param salt               The salt used in the PBKDF2 derivation.
     * @return The decrypted master key as a byte array.
     * @throws RuntimeException if key decryption fails due to an underlying exception.
     */
    public static byte[] decryptMasterKey(String encryptedMasterKey, String password, byte[] salt) {
        try {
            byte[] keyFromPassword = deriveKey(password, salt, KEY_LENGTH);
            String masterKeyB64 = decryptWithMasterKey(encryptedMasterKey, keyFromPassword);
            return Base64.getDecoder().decode(masterKeyB64);
        } catch (Exception e) {
            logger.error("Failed to decrypt master key with password", e);
            throw new RuntimeException("Key decryption failed", e);
        }
    }

    /**
     * Derives a cryptographic key from a password and salt using PBKDF2.
     *
     * @param password  The password string.
     * @param salt      The salt bytes.
     * @param keyLength The desired length of the derived key in bits.
     * @return The derived key as a byte array.
     * @throws NoSuchAlgorithmException if the PBKDF2 algorithm is not available.
     * @throws InvalidKeySpecException  if the provided key specification is invalid.
     */
    private static byte[] deriveKey(String password, byte[] salt, int keyLength) throws NoSuchAlgorithmException, InvalidKeySpecException {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, keyLength);
        SecretKeyFactory factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM);
        return factory.generateSecret(spec).getEncoded();
    }
}