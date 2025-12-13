package com.mrtigra.passwordmanger;

import com.google.gson.annotations.SerializedName;

/**
 * Класс данных, представляющий сериализуемые данные записи пароля.
 * Используется в основном для сериализации и десериализации JSON с помощью Gson.
 * Содержит основную информацию о PasswordEntry без свойств JavaFX.
 */
public class PasswordEntryData {

    @SerializedName("id")
    private String id;

    @SerializedName("title")
    private String title;

    @SerializedName("username")
    private String username;

    @SerializedName("encryptedPassword")
    private String encryptedPassword;

    @SerializedName("url")
    private String url;

    @SerializedName("notes")
    private String notes;

    @SerializedName("encryptionType")
    private String encryptionType;

    @SerializedName("key")
    private String key;

    @SerializedName("salt")
    private String salt;

    @SerializedName("isPlainText")
    private boolean isPlainText;

    /**
     * Конструктор по умолчанию, необходимый для десериализации Gson.
     */
    public PasswordEntryData() {}

    /**
     * Полный конструктор для создания объекта PasswordEntryData.
     *
     * @param id                 Уникальный идентификатор записи.
     * @param title              Описательный заголовок записи (например, "Учетная запись Gmail").
     * @param username           Имя пользователя, связанное с записью.
     * @param encryptedPassword  Строка пароля, обработанная в соответствии с типом шифрования (например, зашифрованная, хешированная или обычный текст).
     * @param url                Необязательный URL, связанный с записью.
     * @param notes              Необязательные заметки для записи.
     * @param encryptionType     Тип шифрования/хеширования, использованный для пароля ("BASE64", "MD5" и т.д.).
     * @param key                Ключ в формате Base64, используемый для шифрования (если применимо, например, для "FEISTEL").
     * @param salt               Соль в формате Base64, используемая для шифрования/хеширования (если применимо, например, для типов "_WITH_SALT").
     * @param isPlainText        Флаг, указывающий, хранится ли пароль в виде обычного текста (true) или обработан (false).
     */
    public PasswordEntryData(String id, String title, String username, String encryptedPassword,
                             String url, String notes, String encryptionType, String key, String salt, boolean isPlainText) {
        this.id = id;
        this.title = title;
        this.username = username;
        this.encryptedPassword = encryptedPassword;
        this.url = url;
        this.notes = notes;
        this.encryptionType = encryptionType;
        this.key = key;
        this.salt = salt;
        this.isPlainText = isPlainText;
    }

    // Геттеры и сеттеры
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEncryptedPassword() { return encryptedPassword; }
    public void setEncryptedPassword(String encryptedPassword) { this.encryptedPassword = encryptedPassword; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getEncryptionType() { return encryptionType; }
    public void setEncryptionType(String encryptionType) { this.encryptionType = encryptionType; }

    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }

    public String getSalt() { return salt; }
    public void setSalt(String salt) { this.salt = salt; }

    public boolean isPlainText() { return isPlainText; }
    public void setPlainText(boolean isPlainText) { this.isPlainText = isPlainText; }
}