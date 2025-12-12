package com.mrtigra.passwordmanger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

/**
 * Service class responsible for user management:
 * - Loading/saving user data via UserStorageService
 * - Registering new users with secure password hashing
 * - Authenticating existing users by verifying passwords
 * - Changing user password securely
 */
public class UserService {
    private static final Logger logger = LogManager.getLogger(UserService.class);

    private static final String USER_FILE_PATH = "user_data.json";
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    private static final String PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int SALT_BYTE_SIZE = 32; // 256 bits
    private static final int HASH_BYTE_SIZE = 32; // 256 bits
    private static final int PBKDF2_ITERATIONS = 100000;

    /**
     * Checks if a user data file already exists.
     *
     * @return true if user exists, false otherwise.
     * @throws IOException if there's an issue reading the file.
     */
    public boolean doesUserExist() throws IOException {
        File userFile = new File(USER_FILE_PATH);
        return userFile.exists();
    }

    /**
     * Loads the existing user from the file system via UserStorageService.
     *
     * @return The loaded User object, or null if the file doesn't exist.
     * @throws IOException if there's an issue reading the file.
     */
    public User loadUser() throws IOException {
        // Delegate loading to UserStorageService
        return UserStorageService.loadUser();
    }

    /**
     * Saves a user object to the file system via UserStorageService.
     *
     * @param user The User object to save.
     * @throws IOException if there's an issue writing the file.
     */
    public void saveUser(User user) throws IOException {
        // Delegate saving to UserStorageService
        UserStorageService.saveUser(user);
    }

    /**
     * Registers a new user.
     * Generates salt, hashes the password, creates a User object, and saves it.
     *
     * @param login    The desired login name.
     * @param password The raw password provided by the user.
     * @return The newly created User object.
     * @throws IOException              if there's an issue saving the user data.
     * @throws NoSuchAlgorithmException if the hashing algorithm is not available.
     * @throws InvalidKeySpecException  if the key specification is invalid.
     */
    public User registerUser(String login, String password) throws IOException, NoSuchAlgorithmException, InvalidKeySpecException {
        // byte[] salt = generateSalt(); // <-- НЕПРАВИЛЬНО
        byte[] salt = UserService.generateSalt(); // <-- ПРАВИЛЬНО (статический вызов)
        // byte[] hash = pbkdf2(password.toCharArray(), salt); // <-- НЕПРАВИЛЬНО
        byte[] hash = UserService.pbkdf2(password.toCharArray(), salt); // <-- ПРАВИЛЬНО (статический вызов)
        byte[] masterKey = CryptoService.generateMasterKey();
        String encryptedMasterKey = CryptoService.encryptMasterKey(masterKey, password, salt);
        User newUser = new User(
                login,
                Base64.getEncoder().encodeToString(hash),
                Base64.getEncoder().encodeToString(salt),
                "AES",
                "HandSansUI", // Шрифт по умолчанию при регистрации
                "dark",
                encryptedMasterKey // ← новое поле
        );
        saveUser(newUser);
        return newUser;
    }

    /**
     * Authenticates a user by comparing the provided login and password with the stored hash.
     * Throws UserNotFoundException if the user data file does not exist.
     *
     * @param login           The login name entered by the user.
     * @param passwordAttempt The password entered by the user.
     * @return The authenticated User object if credentials are valid, null otherwise.
     * @throws IOException              if there's an issue loading the user data.
     * @throws UserNotFoundException if no user data file exists.
     */
    // src/main/java/com/mrtigra/passwordmanger/UserService.java
    // ...
    public User authenticateUser(String login, String passwordAttempt) throws IOException, UserNotFoundException {
        User storedUser;
        try {
            storedUser = loadUser(); // loadUser() выбрасывает IOException
        } catch (IOException e) { // <-- Перехватываем IOException
            // Если loadUser не может прочитать файл (включая его отсутствие), выбрасываем UserNotFoundException
            // Это покрывает случаи: файл не существует, недоступен и т.д.
            if (e.getCause() instanceof java.io.FileNotFoundException || !new File(USER_FILE_PATH).exists()) {
                // Явно проверяем на отсутствие файла для точности
                logger.warn("Authentication failed: user data file does not exist.");
                throw new UserNotFoundException("No user data file found.", e);
            } else {
                // Другие ошибки IO при чтении существующего файла
                logger.error("Authentication failed: error reading user data file: {}", e.getMessage());
                throw new UserNotFoundException("Error reading user data file.", e);
            }
        }

        // Остальная логика аутентификации
        if (storedUser == null) {
            // Этот случай теперь не должен вызывать исключение, так как loadUser() возвращает null, если файл не существует, но мы его уже обработали выше.
            // Однако, если loadUser() вернул null, но файл *существует*, это ошибка данных.
            // Для простоты оставим как есть, но логика выше покрывает основной случай.
            logger.warn("Authentication failed: user data file exists but is empty or invalid.");
            return null; // или бросить исключение?
        }

        if (!storedUser.getLogin().equals(login)) {
            logger.warn("Authentication failed: invalid login for user '{}'", login);
            return null;
        }

        if (verifyPassword(passwordAttempt, storedUser.getStoredHash(), storedUser.getSalt())) {
            logger.info("Authentication successful for user: {}", login);
            return storedUser;
        } else {
            logger.warn("Authentication failed: invalid password for user '{}'", login);
            return null;
        }
    }
// ...

    /**
     * Changes the password for the given user.
     * Verifies the old password, generates a new salt, hashes the new password, and saves the updated user.
     *
     * @param user        The user whose password needs to be changed.
     * @param oldPassword The current password provided by the user.
     * @param newPassword The new password provided by the user.
     * @return true if the password was successfully changed, false otherwise (e.g., wrong old password).
     * @throws IOException if there's an issue saving the updated user data.
     */
    // Простая сигнатура: User, oldPass, newPass
    public boolean changeUserPassword(User user, String oldPassword, String newPassword) throws IOException {
        // First, verify the old password against the stored hash
        if (!verifyPassword(oldPassword, user.getStoredHash(), user.getSalt())) {
            logger.warn("Password change failed: incorrect old password for user '{}'", user.getLogin());
            return false; // Old password is incorrect
        }

        // Generate a new salt for the new password
        byte[] newSalt;
        try {
            newSalt = generateSalt();
        } catch (NoSuchAlgorithmException e) {
            logger.error("Error generating new salt during password change: {}", e.getMessage(), e);
            throw new IOException("Error generating secure salt.", e);
        }

        // Hash the new password with the new salt
        byte[] newHash;
        try {
            newHash = pbkdf2(newPassword.toCharArray(), newSalt);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            logger.error("Error hashing new password during change: {}", e.getMessage(), e);
            throw new IOException("Error hashing new password.", e);
        }

        // Update the user object with the new hash and salt
        user.setStoredHash(java.util.Base64.getEncoder().encodeToString(newHash));
        user.setSalt(java.util.Base64.getEncoder().encodeToString(newSalt));

        // Save the updated user object back to the file system
        saveUser(user);
        logger.info("Successfully changed password for user: {}", user.getLogin());
        return true; // Password change successful
    }

    // --- Internal methods for PBKDF2 hashing ---
    public static byte[] generateSalt() throws NoSuchAlgorithmException {
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[SALT_BYTE_SIZE];
        random.nextBytes(salt);
        return salt;
    }

    public static byte[] pbkdf2(char[] password, byte[] salt) throws NoSuchAlgorithmException, InvalidKeySpecException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, PBKDF2_ITERATIONS, HASH_BYTE_SIZE * 8);
        SecretKeyFactory skf = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM);
        return skf.generateSecret(spec).getEncoded();
    }

    private boolean verifyPassword(String passwordAttempt, String storedHashBase64, String saltBase64) {
        try {
            byte[] salt = java.util.Base64.getDecoder().decode(saltBase64);
            byte[] storedHash = java.util.Base64.getDecoder().decode(storedHashBase64);
            byte[] hashAttempt = pbkdf2(passwordAttempt.toCharArray(), salt);
            return MessageDigest.isEqual(storedHash, hashAttempt);
        } catch (Exception e) {
            logger.error("Error verifying password: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * Updates the user's settings (like font family, etc.) without changing the password.
     *
     * @param user The user with updated settings.
     * @throws IOException if there's an issue saving the user data.
     */
    public void updateUserSettings(User user) throws IOException {
        saveUser(user); // Просто перезаписываем весь объект User
    }
}