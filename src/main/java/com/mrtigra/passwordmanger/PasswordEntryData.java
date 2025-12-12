package com.mrtigra.passwordmanger;

import com.google.gson.annotations.SerializedName;

/**
 * Data class representing the serializable data of a password entry.
 * Used primarily for JSON serialization and deserialization with Gson.
 * Contains the core information of a PasswordEntry without JavaFX properties.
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
     * Default constructor required for Gson deserialization.
     */
    public PasswordEntryData() {}

    /**
     * Full constructor for creating a PasswordEntryData object.
     *
     * @param id                 Unique identifier for the entry.
     * @param title              Descriptive title for the entry (e.g., "Gmail Account").
     * @param username           Username associated with the entry.
     * @param encryptedPassword  The password string, processed according to the encryption type (e.g., encrypted, hashed, or plain text).
     * @param url                Optional URL related to the entry.
     * @param notes              Optional notes for the entry.
     * @param encryptionType     The type of encryption/hashing used for the password ("BASE64", "MD5", etc.).
     * @param key                The Base64-encoded key used for encryption (if applicable, e.g., for "FEISTEL").
     * @param salt               The Base64-encoded salt used for encryption/hashing (if applicable, e.g., for "_WITH_SALT" types).
     * @param isPlainText        Flag indicating if the password is stored in plain text (true) or processed (false).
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

    // Getters and Setters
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