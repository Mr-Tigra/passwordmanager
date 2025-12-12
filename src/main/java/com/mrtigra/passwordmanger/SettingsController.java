package com.mrtigra.passwordmanger;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;

/**
 * Controller for the settings dialog.
 * Handles user configuration such as font selection, theme (dark/light),
 * and master password change. It also manages the application of these settings
 * to the main window.
 */
public class SettingsController {
    private static final Logger logger = LogManager.getLogger(SettingsController.class);

    @FXML private BorderPane settingsRoot;
    @FXML private ComboBox<String> fontCombo;
    @FXML private CheckBox darkModeToggle; // <-- Added theme toggle

    // Fields for changing the password
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmNewPasswordField;
    @FXML private Button changePasswordButton;

    // Settings dialog control buttons
    @FXML private Button applySettingsButton;
    @FXML private Button okSettingsButton;
    @FXML private Button cancelSettingsButton;

    private User currentUser;
    private UserService userService;
    private MainController mainController;

    /**
     * Initializes the settings controller.
     * Populates the font combo box and sets up the theme toggle listener.
     */
    public void initialize() {
        // Load available fonts from MainApp
        fontCombo.getItems().addAll(MainApp.availableFonts);
        // Initialize theme checkbox
        darkModeToggle.setText("Тёмная тема");
        if (currentUser == null) {
            darkModeToggle.setSelected(true);
        }
        darkModeToggle.setOnAction(e -> {
            if (mainController != null) {
                mainController.applyUserTheme(); // Update theme immediately on change
            }
        });
        // Encryption setup (if used)
//        encryptionTypeCombo.getItems().addAll("AES", "Feistel Cipher");
//        encryptionTypeCombo.getSelectionModel().selectFirst();
    }

    /**
     * Sets the current user and user service.
     * Loads the user's current settings into the UI.
     *
     * @param user    The current user.
     * @param service The user service for saving settings.
     */
    public void setCurrentUserAndService(User user, UserService service) {
        this.currentUser = user;
        this.userService = service;
        loadCurrentSettings();
    }

    /**
     * Sets the reference to the main controller.
     *
     * @param mainController The main controller instance.
     */
    public void setMainController(MainController mainController) {
        this.mainController = mainController;
    }

    /**
     * Loads the current user's settings (font, theme) into the UI components.
     */
    private void loadCurrentSettings() {
        if (currentUser != null) {
            // Load font
            String currentFont = currentUser.getFontFamily();
            if (currentFont != null && !currentFont.isEmpty()) {
                fontCombo.setValue(
                        fontCombo.getItems().stream()
                                .filter(name -> name.equals(currentFont))
                                .findFirst()
                                .orElse(currentFont)
                );
            } else {
                fontCombo.getSelectionModel().selectFirst();
            }
            // Load theme: compare string with "dark"
            darkModeToggle.setSelected("dark".equalsIgnoreCase(currentUser.getTheme()));
        }
    }

    /**
     * Handles the "Apply" button click.
     * Saves the settings and applies the new font and theme to the main window.
     */
    @FXML
    private void handleApply() {
        saveSettings();
        if (mainController != null) {
            mainController.applyUserFont();
            mainController.applyUserTheme();
        }
        logger.info("Settings applied and theme/font updated.");
    }

    /**
     * Handles the "OK" button click.
     * Saves the settings, applies them, and closes the settings dialog.
     */
    @FXML
    private void handleOK() {
        saveSettings();
        if (mainController != null) {
            mainController.applyUserFont();
            mainController.applyUserTheme();
        }
        ((Stage) okSettingsButton.getScene().getWindow()).close();
    }

    /**
     * Handles the "Cancel" button click.
     * Closes the settings dialog without saving changes.
     */
    @FXML
    private void handleCancel() {
        ((Stage) cancelSettingsButton.getScene().getWindow()).close();
    }

    /**
     * Saves the current settings (font, theme) to the user object and the file system.
     */
    public void saveSettings() {
        try {
            // Save font
            String selectedFont = fontCombo.getValue();
            if (selectedFont != null) {
                currentUser.setFontFamily(selectedFont);
            }
            // Save theme: write "dark" or "light" as a string
            currentUser.setTheme(darkModeToggle.isSelected() ? "dark" : "light");
            // Save to file
            userService.updateUserSettings(currentUser);
            try {
                StorageService.SaveThemes(currentUser);
            } catch (IOException e) {
                logger.warn("Empty Theme file.");
            }
            logger.info("User settings saved: font={}, theme={}",
                    currentUser.getFontFamily(), currentUser.getTheme());
        } catch (IOException e) {
            logger.error("Failed to save user settings: {}", e.getMessage(), e);
            // Apply style to the alert
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Save Failed", "Could not save settings to file.", Alert.AlertType.ERROR, themePath, fontFamily);
        }
    }

    // --- Password Change (updated version) ---

    /**
     * Handles the "Change Password" button click.
     * Validates the input and attempts to change the user's master password.
     */
    @FXML
    private void handleChangePassword() {
        String current = currentPasswordField.getText();
        String newPass = newPasswordField.getText();
        String confirm = confirmNewPasswordField.getText();

        if (current.isEmpty() || newPass.isEmpty() || confirm.isEmpty()) {
            // Apply style to the alert
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Warning", "Missing Fields", "Please fill in all password fields.", Alert.AlertType.WARNING, themePath, fontFamily);
            return;
        }

        if (!newPass.equals(confirm)) {
            // Apply style to the alert
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Passwords Do Not Match", "New password and confirmation do not match.", Alert.AlertType.ERROR, themePath, fontFamily);
            return;
        }

        try {
            // Call the updated UserService method
            // The method now returns a boolean indicating success/failure.
            boolean passwordChanged = userService.changeUserPassword(currentUser, current, newPass);

            if (passwordChanged) {
                logger.info("Password changed for: {}", currentUser.getLogin());
                // Apply style to the alert
                String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
                String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
                String themePath = MainController.THEMES_MAP.get(theme);
                WindowUtils.showAlert("Success", "Success", "Master password changed successfully.", Alert.AlertType.INFORMATION, themePath, fontFamily);
                ((Stage) changePasswordButton.getScene().getWindow()).close();
            } else {
                // Apply style to the alert
                String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
                String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
                String themePath = MainController.THEMES_MAP.get(theme);
                WindowUtils.showAlert("Error", "Incorrect Password", "Current password is incorrect.", Alert.AlertType.ERROR, themePath, fontFamily);
            }
        } catch (Exception e) {
            logger.error("Failed to change password: {}", e.getMessage(), e);
            // Apply style to the alert
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Change Failed", "Could not update password. Check logs.", Alert.AlertType.ERROR, themePath, fontFamily);
        }
    }

    // --- Window Management (remains unchanged) ---
    @FXML
    private void closeWindow() {
        WindowUtils.close((Stage) settingsRoot.getScene().getWindow(), currentUser);
    }
}