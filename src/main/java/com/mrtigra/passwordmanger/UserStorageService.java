package com.mrtigra.passwordmanger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;

/**
 * Класс сервиса, отвечающий за хранение и загрузку объекта User в/из файловой системы.
 * Этот класс обрабатывает только операции ввода-вывода, а не бизнес-логику создания пользователя или проверки пароля.
 */
public class UserStorageService {

    private static final Logger logger = LogManager.getLogger(UserStorageService.class);

    private static final String USER_FILE_PATH = "user_data.json";
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Сохраняет объект пользователя в файловую систему.
     *
     * @param user Объект User для сохранения.
     * @throws IOException если возникает проблема с записью файла.
     */
    public static void saveUser(User user) throws IOException {
        try (FileWriter writer = new FileWriter(USER_FILE_PATH)) {
            gson.toJson(user, writer);
            logger.info("Пользовательские данные сохранены в {}", USER_FILE_PATH);
        }
    }

    /**
     * Загружает объект пользователя из файловой системы.
     * Возвращает null, если файл не существует.
     *
     * @return Загруженный объект User или null, если файл не существует или недоступен.
     * @throws IOException если возникает проблема с чтением файла (кроме его отсутствия).
     */
    public static User loadUser() throws IOException {
        File userFile = new File(USER_FILE_PATH);
        if (!userFile.exists()) {
            logger.info("Файл данных пользователя {} не существует.", USER_FILE_PATH);
            return null;
        }
        try (FileReader reader = new FileReader(userFile)) {
            User user = gson.fromJson(reader, User.class);
            logger.info("Пользовательские данные загружены из {}", USER_FILE_PATH);
            return user;
        } catch (FileNotFoundException e) {
            logger.error("Файл данных пользователя {} исчез или недоступен: {}", USER_FILE_PATH, e.getMessage());
            throw new IOException("Файл данных пользователя недоступен.", e);
        }
    }

    /**
     * Обновляет настройки пользователя (например, семейство шрифтов и т.д.) без изменения пароля.
     * Это удобный метод, который просто сохраняет объект пользователя.
     *
     * @param user Пользователь с обновленными настройками.
     * @throws IOException если возникает проблема с сохранением пользовательских данных.
     */
    public void updateUserSettings(User user) throws IOException {
        saveUser(user);
    }
}