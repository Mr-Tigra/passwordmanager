package com.mrtigra.passwordmanger;

import com.google.gson.annotations.SerializedName;

/**
 * Represents a user of the password manager application.
 * Contains user-specific information like login, hashed master password,
 * default encryption method, font preference, and theme preference.
 */
public class User {
    // Fields for storing user data
    @SerializedName("login")
    private String login;
    @SerializedName("storedHash")
    private String storedHash;
    @SerializedName("salt")
    private String salt;
    @SerializedName("selectedEncryptionMethod")
    private String selectedEncryptionMethod;
    @SerializedName("fontFamily") // NEW
    private String fontFamily;
    @SerializedName("theme") // UPDATED: replacing a flag with the specific theme name
    private String theme;
    @SerializedName("encryptedMasterKey")
    private String encryptedMasterKey; // encrypted AES key (in Base64)

    /**
     * Constructor for creating a new user (typically during registration).
     *
     * @param login                    The user's login name.
     * @param storedHash               The Base64-encoded hash of the master password.
     * @param salt                     The Base64-encoded salt used for hashing the master password.
     * @param selectedEncryptionMethod The default encryption method for new entries.
     * @param fontFamily               The preferred UI font family.
     * @param theme                    The preferred UI theme ("light" or "dark").
     * @param encryptedMasterKey       The MasterKey
     */

    public User(String login, String storedHash, String salt, String selectedEncryptionMethod, String fontFamily, String theme, String encryptedMasterKey) {
        this.login = login;
        this.storedHash = storedHash; // Already a Base64 string
        this.salt = salt;             // Already a Base64 string
        this.selectedEncryptionMethod = selectedEncryptionMethod;
        this.fontFamily = fontFamily != null ? fontFamily : "sans-serif";
        this.theme = theme != null ? theme : "dark"; // Set the theme, defaulting to "dark"
        this.encryptedMasterKey = encryptedMasterKey;
    }

    // --- Getters ---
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
    public String getTheme() { // UPDATED: getter now returns the theme string
        return theme;
    }
    public String getEncryptedMasterKey() { return encryptedMasterKey; }

    // --- Setters ---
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
    public void setTheme(String theme) { // UPDATED: setter accepts a theme string
        this.theme = theme != null ? theme : "dark";
    }
    public void setEncryptedMasterKey(String key) { this.encryptedMasterKey = key; }
}