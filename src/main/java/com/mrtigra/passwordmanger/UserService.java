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
 * Класс сервиса, отвечающий за управление пользователями:
 * - Загрузка/сохранение пользовательских данных через UserStorageService
 * - Регистрация новых пользователей с безопасным хешированием паролей
 * - Аутентификация существующих пользователей путем проверки паролей
 * - Безопасное изменение пароля пользователя
 */
public class UserService {
    private static final Logger logger = LogManager.getLogger(UserService.class);

    private static final String USER_FILE_PATH = "user_data.json";
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    private static final String PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int SALT_BYTE_SIZE = 32;
    private static final int HASH_BYTE_SIZE = 32;
    private static final int PBKDF2_ITERATIONS = 100000;

    /**
     * Проверяет, существует ли файл данных пользователя.
     *
     * @return true, если пользователь существует, иначе false.
     * @throws IOException если возникает проблема с чтением файла.
     */
    public boolean doesUserExist() throws IOException {
        File userFile = new File(USER_FILE_PATH);
        return userFile.exists();
    }

    /**
     * Загружает существующего пользователя из файловой системы через UserStorageService.
     *
     * @return Загруженный объект User или null, если файл не существует.
     * @throws IOException если возникает проблема с чтением файла.
     */
    public User loadUser() throws IOException {
        return UserStorageService.loadUser();
    }

    /**
     * Сохраняет объект пользователя в файловой системе через UserStorageService.
     *
     * @param user Объект User для сохранения.
     * @throws IOException если возникает проблема с записью файла.
     */
    public void saveUser(User user) throws IOException {
        UserStorageService.saveUser(user);
    }

    /**
     * Регистрирует нового пользователя.
     * Генерирует соль, хеширует пароль, создает объект User и сохраняет его.
     *
     * @param login    Желаемое имя для входа.
     * @param password Необработанный пароль, предоставленный пользователем.
     * @return Новый созданный объект User.
     * @throws IOException              если возникает проблема с сохранением пользовательских данных.
     * @throws NoSuchAlgorithmException если алгоритм хеширования недоступен.
     * @throws InvalidKeySpecException  если спецификация ключа недействительна.
     */
    public User registerUser(String login, String password) throws IOException, NoSuchAlgorithmException, InvalidKeySpecException {
        byte[] salt = UserService.generateSalt();
        byte[] hash = UserService.pbkdf2(password.toCharArray(), salt);
        byte[] masterKey = CryptoService.generateMasterKey();
        String encryptedMasterKey = CryptoService.encryptMasterKey(masterKey, password, salt);
        User newUser = new User(
                login,
                Base64.getEncoder().encodeToString(hash),
                Base64.getEncoder().encodeToString(salt),
                "AES",
                "HandSansUI",
                "dark",
                encryptedMasterKey
        );
        saveUser(newUser);
        return newUser;
    }

    /**
     * Аутентифицирует пользователя, сравнивая предоставленные имя входа и пароль с сохраненным хешем.
     * Выбрасывает UserNotFoundException, если файл данных пользователя не существует.
     *
     * @param login           Имя входа, введенное пользователем.
     * @param passwordAttempt Пароль, введенный пользователем.
     * @return Аутентифицированный объект User, если учетные данные действительны, иначе null.
     * @throws IOException              если возникает проблема с загрузкой пользовательских данных.
     * @throws UserNotFoundException если файл данных пользователя не существует.
     */

    public User authenticateUser(String login, String passwordAttempt) throws IOException, UserNotFoundException {
        User storedUser;
        try {
            storedUser = loadUser();
        } catch (IOException e) {
            if (e.getCause() instanceof java.io.FileNotFoundException || !new File(USER_FILE_PATH).exists()) {
                logger.warn("Аутентификация не удалась: файл данных пользователя не существует.");
                throw new UserNotFoundException("Файл данных пользователя не найден.", e);
            } else {
                logger.error("Аутентификация не удалась: ошибка чтения файла данных пользователя: {}", e.getMessage());
                throw new UserNotFoundException("Ошибка чтения файла данных пользователя.", e);
            }
        }

        if (storedUser == null) {
            logger.warn("Аутентификация не удалась: файл данных пользователя существует, но пуст или недействителен.");
            return null;
        }

        if (!storedUser.getLogin().equals(login)) {
            logger.warn("Аутентификация не удалась: неверный логин для пользователя '{}'", login);
            return null;
        }

        if (verifyPassword(passwordAttempt, storedUser.getStoredHash(), storedUser.getSalt())) {
            logger.info("Аутентификация успешна для пользователя: {}", login);
            return storedUser;
        } else {
            logger.warn("Аутентификация не удалась: неверный пароль для пользователя '{}'", login);
            return null;
        }
    }

    /**
     * Изменяет пароль для заданного пользователя.
     * Проверяет старый пароль, генерирует новую соль, хеширует новый пароль и сохраняет обновленного пользователя.
     *
     * @param user        Пользователь, чей пароль нужно изменить.
     * @param oldPassword Текущий пароль, предоставленный пользователем.
     * @param newPassword Новый пароль, предоставленный пользователем.
     * @return true, если пароль был успешно изменен, иначе false (например, неверный старый пароль).
     * @throws IOException если возникает проблема с сохранением обновленных пользовательских данных.
     */
    public boolean changeUserPassword(User user, String oldPassword, String newPassword) throws IOException {
        if (!verifyPassword(oldPassword, user.getStoredHash(), user.getSalt())) {
            logger.warn("Изменение пароля не удалось: неверный старый пароль для пользователя '{}'", user.getLogin());
            return false;
        }

        byte[] newSalt;
        try {
            newSalt = generateSalt();
        } catch (NoSuchAlgorithmException e) {
            logger.error("Ошибка генерации новой соли во время изменения пароля: {}", e.getMessage(), e);
            throw new IOException("Ошибка генерации безопасной соли.", e);
        }

        byte[] newHash;
        try {
            newHash = pbkdf2(newPassword.toCharArray(), newSalt);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            logger.error("Ошибка хеширования нового пароля во время изменения: {}", e.getMessage(), e);
            throw new IOException("Ошибка хеширования нового пароля.", e);
        }

        user.setStoredHash(java.util.Base64.getEncoder().encodeToString(newHash));
        user.setSalt(java.util.Base64.getEncoder().encodeToString(newSalt));
        saveUser(user);
        logger.info("Успешно изменен пароль для пользователя: {}", user.getLogin());
        return true;
    }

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
            logger.error("Ошибка проверки пароля: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * Обновляет настройки пользователя (например, семейство шрифтов и т.д.) без изменения пароля.
     *
     * @param user Пользователь с обновленными настройками.
     * @throws IOException если возникает проблема с сохранением пользовательских данных.
     */
    public void updateUserSettings(User user) throws IOException {
        saveUser(user);
    }
}