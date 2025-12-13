package com.mrtigra.passwordmanger;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Представляет одну запись пароля в приложении менеджера паролей.
 * Содержит сведения, такие как заголовок, имя пользователя, зашифрованный пароль, URL, заметки,
 * и информацию о методе шифрования, который использовался (тип, ключ, соль).
 */
public class PasswordEntry {

    private final StringProperty id = new SimpleStringProperty();
    private final StringProperty title = new SimpleStringProperty();
    private final StringProperty username = new SimpleStringProperty();
    private final StringProperty encryptedPassword = new SimpleStringProperty();
    private final StringProperty url = new SimpleStringProperty();
    private final StringProperty notes = new SimpleStringProperty();
    private final StringProperty encryptionType = new SimpleStringProperty();
    private final StringProperty key = new SimpleStringProperty();
    private final StringProperty salt = new SimpleStringProperty();
    private boolean isPlainText;

    /**
     * Конструктор для создания новой записи пароля.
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
    public PasswordEntry(String id, String title, String username, String encryptedPassword,
                         String url, String notes, String encryptionType, String key, String salt, boolean isPlainText) {
        this.id.set(id);
        this.title.set(title);
        this.username.set(username);
        this.encryptedPassword.set(encryptedPassword);
        this.url.set(url);
        this.notes.set(notes);
        this.encryptionType.set(encryptionType);
        this.key.set(key);
        this.salt.set(salt);
        this.isPlainText = isPlainText;
    }


    // --- Геттеры (возвращают Property) ---
    public StringProperty idProperty() { return id; }
    public StringProperty titleProperty() { return title; }
    public StringProperty usernameProperty() { return username; }
    public StringProperty encryptedPasswordProperty() { return encryptedPassword; }
    public StringProperty urlProperty() { return url; }
    public StringProperty notesProperty() { return notes; }
    public StringProperty encryptionTypeProperty() { return encryptionType; }
    public StringProperty keyProperty() { return key; }
    public StringProperty saltProperty() { return salt; }
    public String getId() { return id.get(); }
    public String getTitle() { return title.get(); }
    public String getUsername() { return username.get(); }
    public String getEncryptedPassword() { return encryptedPassword.get(); }
    public String getUrl() { return url.get(); }
    public String getNotes() { return notes.get(); }
    public String getEncryptionType() { return encryptionType.get(); }
    public String getKey() { return key.get(); }
    public String getSalt() { return salt.get(); }
    public boolean isPlainText() { return isPlainText; }

    // --- Сеттеры (устанавливают значения) ---
    public void setId(String id) { this.id.set(id); }
    public void setTitle(String title) { this.title.set(title); }
    public void setUsername(String username) { this.username.set(username); }
    public void setEncryptedPassword(String encryptedPassword) { this.encryptedPassword.set(encryptedPassword); }
    public void setUrl(String url) { this.url.set(url); }
    public void setNotes(String notes) { this.notes.set(notes); }
    public void setEncryptionType(String encryptionType) { this.encryptionType.set(encryptionType); }
    public void setKey(String key) { this.key.set(key); }
    public void setSalt(String salt) { this.salt.set(salt); }
    public void setPlainText(boolean plainText) { this.isPlainText = plainText; }

    /**
     * Преобразует этот объект PasswordEntry в объект PasswordEntryData.
     *
     * @return Новый экземпляр PasswordEntryData, содержащий данные из этой записи.
     */
    public PasswordEntryData toData() {
        return new PasswordEntryData(
                this.getId(),
                this.getTitle(),
                this.getUsername(),
                this.getEncryptedPassword(),
                this.getUrl(),
                this.getNotes(),
                this.getEncryptionType(),
                this.getKey(),
                this.getSalt(),
                this.isPlainText()
        );
    }

    /**
     * Создает объект PasswordEntry из объекта PasswordEntryData.
     *
     * @param data Объект PasswordEntryData, содержащий данные записи.
     * @return Новый экземпляр PasswordEntry, заполненный данными из предоставленного объекта.
     */
    public static PasswordEntry fromData(PasswordEntryData data) {
        PasswordEntry entry = new PasswordEntry(
                data.getId(),
                data.getTitle(),
                data.getUsername(),
                data.getEncryptedPassword(),
                data.getUrl(),
                data.getNotes(),
                data.getEncryptionType(),
                data.getKey(),
                data.getSalt(),
                data.isPlainText()
        );
        return entry;
    }
}