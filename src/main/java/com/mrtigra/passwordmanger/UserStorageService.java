package com.mrtigra.passwordmanger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;

/**
 * Service class responsible for storing and loading the User object to/from the file system.
 * This class handles only the I/O operations, not the business logic of user creation or password verification.
 */
public class UserStorageService {

    private static final Logger logger = LogManager.getLogger(UserStorageService.class);

    private static final String USER_FILE_PATH = "user_data.json";
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Saves a user object to the file system.
     *
     * @param user The User object to save.
     * @throws IOException if there's an issue writing the file.
     */
    public static void saveUser(User user) throws IOException {
        try (FileWriter writer = new FileWriter(USER_FILE_PATH)) {
            gson.toJson(user, writer);
            logger.info("User data saved to {}", USER_FILE_PATH);
        }
    }

    /**
     * Loads a user object from the file system.
     * Returns null if the file does not exist.
     *
     * @return The loaded User object, or null if the file doesn't exist or is inaccessible.
     * @throws IOException if there's an issue reading the file (other than it not existing).
     */
    // Метод loadUser теперь выбрасывает IOException
    public static User loadUser() throws IOException { // <-- IOException, а не FileNotFoundException
        File userFile = new File(USER_FILE_PATH);
        if (!userFile.exists()) {
            logger.info("User data file {} does not exist.", USER_FILE_PATH);
            return null; // Возвращаем null, если файл не существует
        }
        // Попробуем прочитать файл
        try (FileReader reader = new FileReader(userFile)) {
            User user = gson.fromJson(reader, User.class);
            logger.info("User data loaded from {}", USER_FILE_PATH);
            return user;
        } catch (FileNotFoundException e) { // <-- Перехватываем конкретный FileNotFoundException
            // Файл существовал, но исчез между .exists() и new FileReader()
            // Или другие проблемы с доступом
            logger.error("User data file {} disappeared or is inaccessible: {}", USER_FILE_PATH, e.getMessage());
            throw new IOException("User data file is inaccessible.", e); // Преобразуем в IOException
        }
    }

    /**
     * Updates the user's settings (like font family, etc.) without changing the password.
     * This is a convenience method that simply saves the user object.
     *
     * @param user The user with updated settings.
     * @throws IOException if there's an issue saving the user data.
     */
    public void updateUserSettings(User user) throws IOException {
        saveUser(user);
    }
}