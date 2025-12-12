package com.mrtigra.passwordmanger;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Represents a single password entry in the password manager application.
 * Contains details such as title, username, encrypted password, URL, notes,
 * and information about the encryption method used (type, key, salt).
 */
public class PasswordEntry {

    // Fields for storing entry data
    private final StringProperty id = new SimpleStringProperty();
    private final StringProperty title = new SimpleStringProperty();
    private final StringProperty username = new SimpleStringProperty();
    private final StringProperty encryptedPassword = new SimpleStringProperty();
    private final StringProperty url = new SimpleStringProperty();
    private final StringProperty notes = new SimpleStringProperty();
    private final StringProperty encryptionType = new SimpleStringProperty();
    private final StringProperty key = new SimpleStringProperty();      // Encryption key (if used), Base64 encoded string
    private final StringProperty salt = new SimpleStringProperty();     // Salt (if used), Base64 encoded string
    private boolean isPlainText;                                        // Flag: whether the password is stored in plain text

    /**
     * Constructor for creating a new password entry.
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


    // --- Getters (return Property) ---
    public StringProperty idProperty() { return id; }
    public StringProperty titleProperty() { return title; }
    public StringProperty usernameProperty() { return username; }
    public StringProperty encryptedPasswordProperty() { return encryptedPassword; }
    public StringProperty urlProperty() { return url; }
    public StringProperty notesProperty() { return notes; }
    public StringProperty encryptionTypeProperty() { return encryptionType; }
    public StringProperty keyProperty() { return key; }
    public StringProperty saltProperty() { return salt; }

    // --- Getters (return values) ---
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

    // --- Setters (set values) ---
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
     * Converts this PasswordEntry object to a PasswordEntryData object.
     *
     * @return A new PasswordEntryData instance containing the data from this entry.
     */
    public PasswordEntryData toData() {
        return new PasswordEntryData(
                this.getId(),
                this.getTitle(),             // getValue() -> get()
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
     * Creates a PasswordEntry object from a PasswordEntryData object.
     *
     * @param data The PasswordEntryData object containing the entry data.
     * @return A new PasswordEntry instance populated with the data from the provided object.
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