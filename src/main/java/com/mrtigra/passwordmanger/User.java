package com.mrtigra.passwordmanger;

import com.google.gson.annotations.SerializedName;

/**
 * Представляет пользователя приложения менеджера паролей.
 * Содержит информацию, специфичную для пользователя, такую как логин, хешированный мастер-пароль,
 * метод шифрования по умолчанию, предпочтение шрифта и предпочтение темы.
 */
public class User {
    @SerializedName("login")
    private String login;
    @SerializedName("storedHash")
    private String storedHash;
    @SerializedName("salt")
    private String salt;
    @SerializedName("selectedEncryptionMethod")
    private String selectedEncryptionMethod;
    @SerializedName("fontFamily")
    private String fontFamily;
    @SerializedName("theme")
    private String theme;
    @SerializedName("encryptedMasterKey")
    private String encryptedMasterKey;

    /**
     * Конструктор для создания нового пользователя (обычно во время регистрации).
     *
     * @param login                    Имя пользователя для входа.
     * @param storedHash               Закодированный в Base64 хеш мастер-пароля.
     * @param salt                     Закодированная в Base64 соль, использованная для хеширования мастер-пароля.
     * @param selectedEncryptionMethod Метод шифрования по умолчанию для новых записей.
     * @param fontFamily               Предпочтительное семейство шрифтов интерфейса.
     * @param theme                    Предпочтительная тема интерфейса ("light" или "dark").
     * @param encryptedMasterKey       Мастер-ключ
     */

    public User(String login, String storedHash, String salt, String selectedEncryptionMethod, String fontFamily, String theme, String encryptedMasterKey) {
        this.login = login;
        this.storedHash = storedHash;
        this.salt = salt;
        this.selectedEncryptionMethod = selectedEncryptionMethod;
        this.fontFamily = fontFamily != null ? fontFamily : "sans-serif";
        this.theme = theme != null ? theme : "dark";
        this.encryptedMasterKey = encryptedMasterKey;
    }

    // --- Геттеры ---
    public String getLogin() {
        return login;
    }
    public String getStoredHash() {
        return storedHash;
    }
    public String getSalt() {
        return salt;
    }
    public String getSelectedEncryptionMethod() {
        return selectedEncryptionMethod;
    }
    public String getFontFamily() {
        return fontFamily;
    }
    public String getTheme() {
        return theme;
    }
    public String getEncryptedMasterKey() { return encryptedMasterKey; }

    // --- Сеттеры ---
    public void setStoredHash(String storedHash) {
        this.storedHash = storedHash;
    }
    public void setSalt(String salt) {
        this.salt = salt;
    }
    public void setSelectedEncryptionMethod(String method) {
        this.selectedEncryptionMethod = method;
    }
    public void setFontFamily(String fontFamily) {
        this.fontFamily = fontFamily != null ? fontFamily : "sans-serif";
    }
    public void setTheme(String theme) {
        this.theme = theme != null ? theme : "dark";
    }
    public void setEncryptedMasterKey(String key) { this.encryptedMasterKey = key; }
}