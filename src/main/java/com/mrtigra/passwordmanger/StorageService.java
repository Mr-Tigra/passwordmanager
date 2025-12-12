// StorageService.java (обновлённый)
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
 * Service class responsible for storing and loading application data.
 * This includes encrypted password entries using the master key and global configuration settings like the default theme.
 */
public class StorageService {
    private static final Logger logger = LogManager.getLogger(StorageService.class);
    private static final String ENCRYPTED_ENTRIES_FILE = "encrypted_entries.dat"; // ЕДИНСТВЕННЫЙ файл
    private static final String GLOBAL_CONFIG_FILE_PATH = "global_config.json";
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    // --- ДЛЯ ПАРОЛЕЙ (через masterKey) ---
    /**
     * Saves the list of password entries to the encrypted storage file.
     * The entries are first converted to PasswordEntryData objects, serialized to JSON,
     * and then encrypted using the provided master key before being written to the file.
     *
     * @param entries   The list of PasswordEntry objects to save.
     * @param masterKey The master key used for encrypting the data.
     * @throws IOException if there's an issue writing the file or encrypting the data.
     */
    public static void saveEntries(List<PasswordEntry> entries, byte[] masterKey) throws IOException {
        List<PasswordEntryData> data = entries.stream().map(PasswordEntry::toData).collect(Collectors.toList());
        String json = gson.toJson(data);
        String encrypted = CryptoService.encryptWithMasterKey(json, masterKey);
        try (FileWriter w = new FileWriter(ENCRYPTED_ENTRIES_FILE)) {
            w.write(encrypted);
        }
        logger.info("Saved {} encrypted entries", entries.size());
    }

    /**
     * Loads the list of password entries from the encrypted storage file.
     * The encrypted data is read from the file, decrypted using the provided master key,
     * deserialized from JSON to PasswordEntryData objects, and then converted back to PasswordEntry objects.
     *
     * @param masterKey The master key used for decrypting the data.
     * @return A list of loaded PasswordEntry objects, or an empty list if the file doesn't exist or is empty.
     * @throws IOException if there's an issue reading the file, decrypting the data, or if the master key is invalid.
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
            logger.error("Decryption failed. Wrong master password?", e);
            throw new IOException("Invalid master password or corrupted data.", e);
        }
    }

    // --- Для глобальной темы (остаётся без изменений) ---
    static class GlobalConfig {
        String defaultTheme;
        public GlobalConfig(String t) { this.defaultTheme = t; }
        public GlobalConfig() {}
    }

    /**
     * Saves the user's current theme as the global default theme.
     * This theme will be used for the login screen and as a fallback.
     *
     * @param currentUser The current user object containing the theme preference.
     * @throws IOException if there's an issue saving the global theme.
     */
    public static void SaveThemes(User currentUser) throws IOException {
        try {
            StorageService.saveGlobalDefaultTheme(currentUser.getTheme());
            logger.info("Saved user's theme '{}' as global default.", currentUser.getTheme());
        } catch (Exception e) {
            logger.error("Failed to save user's theme as global default: {}", e.getMessage(), e);
        }
    }

    /**
     * Loads the global default theme from the configuration file.
     * If the file doesn't exist or the theme is not set, it defaults to "dark".
     *
     * @return The globally configured default theme ("dark" or "light"), or "dark" if not found/invalid.
     * @throws IOException if there's an issue reading the configuration file.
     */
    public static String loadGlobalDefaultTheme() throws IOException {
        Path p = Paths.get(GLOBAL_CONFIG_FILE_PATH);
        if (!Files.exists(p)) return "dark";
        try (FileReader r = new FileReader(p.toFile())) {
            GlobalConfig c = new Gson().fromJson(r, GlobalConfig.class);
            return c != null && c.defaultTheme != null ? c.defaultTheme : "dark";
        } catch (Exception e) {
            logger.warn("Config file invalid, using 'dark'");
            return "dark";
        }
    }

    /**
     * Saves the specified theme as the global default theme in the configuration file.
     *
     * @param theme The theme ("dark" or "light") to save.
     * @throws IOException if there's an issue writing the configuration file.
     */
    public static void saveGlobalDefaultTheme(String theme) throws IOException {
        try (FileWriter w = new FileWriter(GLOBAL_CONFIG_FILE_PATH)) {
            new Gson().toJson(new GlobalConfig(theme), w);
        }
    }
}