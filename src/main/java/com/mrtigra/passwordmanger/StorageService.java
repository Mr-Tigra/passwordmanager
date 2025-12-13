package com.mrtigra.passwordmanger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Класс сервиса, отвечающий за хранение и загрузку данных приложения.
 * Включает зашифрованные записи паролей с использованием мастер-ключа и глобальные настройки конфигурации, такие как тема по умолчанию.
 */
public class StorageService {
    private static final Logger logger = LogManager.getLogger(StorageService.class);
    private static final String ENCRYPTED_ENTRIES_FILE = "encrypted_entries.dat";
    private static final String GLOBAL_CONFIG_FILE_PATH = "global_config.json";
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Сохраняет список записей паролей в зашифрованный файл хранилища.
     * Записи сначала преобразуются в объекты PasswordEntryData, сериализуются в JSON,
     * а затем шифруются с использованием предоставленного мастер-ключа перед записью в файл.
     *
     * @param entries   Список объектов PasswordEntry для сохранения.
     * @param masterKey Мастер-ключ, используемый для шифрования данных.
     * @throws IOException если возникает проблема с записью файла или шифрованием данных.
     */
    public static void saveEntries(List<PasswordEntry> entries, byte[] masterKey) throws IOException {
        List<PasswordEntryData> data = entries.stream().map(PasswordEntry::toData).collect(Collectors.toList());
        String json = gson.toJson(data);
        String encrypted = CryptoService.encryptWithMasterKey(json, masterKey);
        try (FileWriter w = new FileWriter(ENCRYPTED_ENTRIES_FILE)) {
            w.write(encrypted);
        }
        logger.info("Сохранено {} зашифрованных записей", entries.size());
    }

    /**
     * Загружает список записей паролей из зашифрованного файла хранилища.
     * Зашифрованные данные считываются из файла, расшифровываются с использованием предоставленного мастер-ключа,
     * десериализуются из JSON в объекты PasswordEntryData, а затем преобразуются обратно в объекты PasswordEntry.
     *
     * @param masterKey Мастер-ключ, используемый для расшифровки данных.
     * @return Список загруженных объектов PasswordEntry или пустой список, если файл не существует или пуст.
     * @throws IOException если возникает проблема с чтением файла, расшифровкой данных или если мастер-ключ недействителен.
     */
    public static List<PasswordEntry> loadEntries(byte[] masterKey) throws IOException {
        File f = new File(ENCRYPTED_ENTRIES_FILE);
        if (!f.exists()) return new ArrayList<>();
        String encrypted = Files.readString(f.toPath()).trim();
        if (encrypted.isEmpty()) return new ArrayList<>();
        try {
            String json = CryptoService.decryptWithMasterKey(encrypted, masterKey);
            Type listType = new TypeToken<ArrayList<PasswordEntryData>>(){}.getType();
            List<PasswordEntryData> data = gson.fromJson(json, listType);
            return data.stream().map(PasswordEntry::fromData).collect(Collectors.toList());
        } catch (Exception e) {
            logger.error("Расшифровка не удалась. Неверный мастер-пароль?", e);
            throw new IOException("Неверный мастер-пароль или поврежденные данные.", e);
        }
    }

    static class GlobalConfig {
        String defaultTheme;
        public GlobalConfig(String t) { this.defaultTheme = t; }
        public GlobalConfig() {}
    }

    /**
     * Сохраняет текущую тему пользователя как глобальную тему по умолчанию.
     * Эта тема будет использоваться для экрана входа и как резервный вариант.
     *
     * @param currentUser Объект текущего пользователя, содержащий предпочтение темы.
     * @throws IOException если возникает проблема с сохранением глобальной темы.
     */
    public static void SaveThemes(User currentUser) throws IOException {
        try {
            StorageService.saveGlobalDefaultTheme(currentUser.getTheme());
            logger.info("Сохранена тема пользователя '{}' как глобальная по умолчанию.", currentUser.getTheme());
        } catch (Exception e) {
            logger.error("Не удалось сохранить тему пользователя как глобальную по умолчанию: {}", e.getMessage(), e);
        }
    }

    /**
     * Загружает глобальную тему по умолчанию из файла конфигурации.
     * Если файл не существует или тема не установлена, по умолчанию используется "dark".
     *
     * @return Глобально настроенная тема по умолчанию ("dark" или "light") или "dark", если не найдена/недействительна.
     * @throws IOException если возникает проблема с чтением файла конфигурации.
     */
    public static String loadGlobalDefaultTheme() throws IOException {
        Path p = Paths.get(GLOBAL_CONFIG_FILE_PATH);
        if (!Files.exists(p)) return "dark";
        try (FileReader r = new FileReader(p.toFile())) {
            GlobalConfig c = new Gson().fromJson(r, GlobalConfig.class);
            return c != null && c.defaultTheme != null ? c.defaultTheme : "dark";
        } catch (Exception e) {
            logger.warn("Файл конфигурации недействителен, используется 'dark'");
            return "dark";
        }
    }

    /**
     * Сохраняет указанную тему как глобальную тему по умолчанию в файл конфигурации.
     *
     * @param theme Тема ("dark" или "light") для сохранения.
     * @throws IOException если возникает проблема с записью файла конфигурации.
     */
    public static void saveGlobalDefaultTheme(String theme) throws IOException {
        try (FileWriter w = new FileWriter(GLOBAL_CONFIG_FILE_PATH)) {
            new Gson().toJson(new GlobalConfig(theme), w);
        }
    }
}