package com.mrtigra.passwordmanger;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

/**
 * Controller for the entry creation/editing dialog.
 * Handles user input for creating or modifying a password entry,
 * including title, username, password, URL, notes, and encryption settings.
 * It also manages password generation and UI updates based on the selected encryption type.
 */
public class EntryController {
    private static final Logger logger = LogManager.getLogger(EntryController.class);

    @FXML
    private VBox entryRoot;
    @FXML
    private TextField titleField;
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private TextField urlField;
    @FXML
    private TextArea notesArea;
    @FXML
    private ComboBox<String> encryptionTypeCombo;
    @FXML
    private TextField keyField;
    @FXML
    private TextField saltField;
    @FXML
    private CheckBox plainTextCheckBox;
    @FXML
    private Button saveButton;
    @FXML
    private Button cancelButton;

    // --- New FXML elements for password generation ---
    @FXML
    private Slider passwordLengthSlider;
    @FXML
    private Label passwordLengthLabel;

    // --- References to other components ---
    private MainController mainController;
    private User currentUser;
    private PasswordEntry entryToEdit;
    private byte[] masterKey; // 🔑 Field to store the master key for encryption/decryption

    /**
     * Initializes the controller. Sets up the encryption type combo box,
     * adds listeners for UI updates, and configures the password generator slider.
     */
    public void initialize() {
        // Populate the encryption type combo box
        encryptionTypeCombo.getItems().addAll(
                "BASE64", "MD5", "SHA1", "SHA256", "FEISTEL",
                "WITH_SALT", "MD5_WITH_SALT", "SHA1_WITH_SALT", "SHA256_WITH_SALT", "PLAIN_TEXT"
        );
        encryptionTypeCombo.getSelectionModel().selectFirst(); // Select the first option by default
        // Add a listener to update key/salt field visibility based on selection
        encryptionTypeCombo.setOnAction(event -> updateKeySaltVisibility());

        // Initialize the password length slider
        passwordLengthSlider.setMin(12);
        passwordLengthSlider.setMax(32);
        passwordLengthSlider.setValue(12); // Default value
        passwordLengthSlider.setBlockIncrement(1); // Step size
        passwordLengthSlider.setMajorTickUnit(5);
        passwordLengthSlider.setMinorTickCount(0);
        passwordLengthSlider.setSnapToPixel(true);
        passwordLengthSlider.setShowTickMarks(true);
        passwordLengthSlider.setShowTickLabels(true);
        // Add listener to update the label when the slider value changes
        passwordLengthSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            passwordLengthLabel.setText("Длина пароля: " + newVal.intValue());
        });
        passwordLengthLabel.setText("Длина пароля: " + (int) passwordLengthSlider.getValue());

        // Generate random key and salt (for compatibility, though not used for encryption here)
        generateRandomKey();
        generateRandomSalt();
    }

    /**
     * Sets the reference to the main controller.
     *
     * @param controller The main controller instance.
     */
    public void setMainController(MainController controller) {
        this.mainController = controller;
    }

    /**
     * Sets the current user data.
     *
     * @param user The current user.
     */
    public void setUserData(User user) {
        this.currentUser = user;
    }

    /**
     * Sets the data for the entry being edited or prepared for creation.
     * This method also requires the master key for encrypting the password before saving.
     *
     * @param entry     The existing entry to edit, or null for a new entry.
     * @param masterKey The master key used for encrypting the password.
     */
    public void setEntryData(PasswordEntry entry, byte[] masterKey) {
        this.entryToEdit = entry;
        this.masterKey = masterKey;
        if (entry != null) {
            // Populate fields with data from the existing entry
            titleField.setText(entry.getTitle());
            usernameField.setText(entry.getUsername());
            urlField.setText(entry.getUrl());
            notesArea.setText(entry.getNotes());
            // Set the encryption type in the ComboBox
            encryptionTypeCombo.getSelectionModel().select(entry.getEncryptionType());
            keyField.setText(entry.getKey());
            saltField.setText(entry.getSalt());
            plainTextCheckBox.setSelected(entry.isPlainText());
            // 👇 Delayed call to ensure UI is initialized before updating visibility
            javafx.application.Platform.runLater(() -> {
                updateKeySaltVisibility(); // <-- Synchronize field visibility
            });
        } else {
            // For a new entry - do not populate fields, generate random key and salt
            generateRandomKey();
            generateRandomSalt();
            // Optionally set a default encryption type
            encryptionTypeCombo.getSelectionModel().select("BASE64");
            javafx.application.Platform.runLater(() -> {
                updateKeySaltVisibility();
            });
        }
    }

    @FXML
    private void minimizeWindow() {
        Stage stage = (Stage) entryRoot.getScene().getWindow();
        WindowUtils.minimize(stage);
    }

    @FXML
    private void maximizeWindow() {
        Stage stage = (Stage) entryRoot.getScene().getWindow();
        WindowUtils.toggleMaximize(stage);
    }

    @FXML
    private void closeWindow() {
        Stage stage = (Stage) entryRoot.getScene().getWindow();
        WindowUtils.close(stage, currentUser);
    }

    // --- Button handlers ---
    @FXML
    private void handleSave() {
        String title = titleField.getText();
        String username = usernameField.getText();
        String password = passwordField.getText();
        String url = urlField.getText();
        String notes = notesArea.getText();
        String encryptionType = encryptionTypeCombo.getSelectionModel().getSelectedItem();
        String key = keyField.getText();
        String salt = saltField.getText();
        boolean isPlainText = plainTextCheckBox.isSelected();
        if (title.isEmpty() || username.isEmpty()) {
            // Apply style to the alert - get theme and font from currentUser
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Validation", "Title and Username are required.", Alert.AlertType.WARNING, themePath, fontFamily);
            return;
        }
        // Password is required unless the type is PLAIN_TEXT
        if (password.isEmpty() && !"PLAIN_TEXT".equals(encryptionType)) {
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Validation", "Password is required.", Alert.AlertType.WARNING, themePath, fontFamily);
            return;
        }

        try {
            // Encrypt the password using the selected method
            String processedPassword = EncryptionService.encrypt(password, encryptionType, key, salt, isPlainText);
            PasswordEntry entry;
            if (entryToEdit != null) {
                // Editing an existing entry
                entryToEdit.setTitle(title);
                entryToEdit.setUsername(username);
                entryToEdit.setEncryptedPassword(processedPassword);
                entryToEdit.setUrl(url);
                entryToEdit.setNotes(notes);
                entryToEdit.setEncryptionType(encryptionType);
                entryToEdit.setKey(key);
                entryToEdit.setSalt(salt);
                entryToEdit.setPlainText(isPlainText);
                entry = entryToEdit;
            } else {
                // Creating a new entry
                String id = java.util.UUID.randomUUID().toString();
                entry = new PasswordEntry(id, title, username, processedPassword, url, notes, encryptionType, key, salt, isPlainText);
            }

            // Get the current list and update it
            List<PasswordEntry> entries = new ArrayList<>(mainController.getPasswordEntries());
            if (entryToEdit != null) {
                for (int i = 0; i < entries.size(); i++) {
                    if (entries.get(i).getId().equals(entry.getId())) {
                        entries.set(i, entry);
                        break;
                    }
                }
            } else {
                entries.add(entry);
            }

            // Save the entries list using the master key
            mainController.saveEntries(entries);
            Stage stage = (Stage) saveButton.getScene().getWindow();
            stage.close();
            mainController.refreshTable();
        } catch (Exception e) {
            logger.error("Save failed", e);
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Save Failed", e.getMessage(), Alert.AlertType.ERROR, themePath, fontFamily);
        }
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }

    // --- New handler for password generation ---
    @FXML
    private void generatePassword() {
        int length = (int) passwordLengthSlider.getValue();
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*()_+-=[]{}|;:,.<>?";
        SecureRandom random = new SecureRandom();
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < length; i++) {
            int index = random.nextInt(characters.length());
            password.append(characters.charAt(index));
        }
        passwordField.setText(password.toString());
        logger.info("Generated a new password with length: {}.", length);
    }

    // --- Helper methods ---
    private String generateId() {
        return java.util.UUID.randomUUID().toString();
    }

    private void generateRandomKey() {
        byte[] keyBytes = new byte[16];
        new SecureRandom().nextBytes(keyBytes);
        keyField.setText(Base64.getEncoder().encodeToString(keyBytes));
    }

    private void generateRandomSalt() {
        byte[] saltBytes = new byte[16];
        new SecureRandom().nextBytes(saltBytes);
        saltField.setText(Base64.getEncoder().encodeToString(saltBytes));
    }

    // Method to update the visibility of Key/Salt fields - now conditional
    @FXML
    private void updateKeySaltVisibility() {
        String selectedType = encryptionTypeCombo.getSelectionModel().getSelectedItem();
        if (selectedType == null) return;

        // Key is needed for FEISTEL
        boolean keyVisible = "FEISTEL".equals(selectedType);
        // Salt is needed for all types containing "_WITH_SALT" OR equal to "WITH_SALT"
        boolean saltVisible = selectedType.contains("_WITH_SALT") || "WITH_SALT".equals(selectedType);
        // Slider is only needed for PLAIN_TEXT (though generation doesn't apply here directly)
        boolean sliderVisible = "PLAIN_TEXT".equals(selectedType);

        keyField.setVisible(keyVisible);
        keyField.setManaged(keyVisible);
        saltField.setVisible(saltVisible);
        saltField.setManaged(saltVisible);
        passwordLengthSlider.setVisible(sliderVisible);
        passwordLengthSlider.setManaged(sliderVisible);
        passwordLengthLabel.setVisible(sliderVisible);
        passwordLengthLabel.setManaged(sliderVisible);

        // Check if the selected type is irreversible
        if (isIrreversibleType(selectedType)) {
            // Show warning asynchronously to avoid blocking UI initialization
            javafx.application.Platform.runLater(() -> {
                boolean proceed = showIrreversibleWarning(selectedType);
                if (!proceed) {
                    // Revert selection to the previous type
                    String previousType = entryToEdit != null ? entryToEdit.getEncryptionType() : "BASE64";
                    encryptionTypeCombo.getSelectionModel().select(previousType);
                    updateKeySaltVisibility(); // Recursively update UI
                }
            });
        }
    }

    /**
     * Checks if the given encryption type is irreversible (e.g., hash functions).
     *
     * @param type The encryption type to check.
     * @return True if the type is irreversible, false otherwise.
     */
    private boolean isIrreversibleType(String type) {
        return type.equals("MD5") ||
                type.equals("SHA1") ||
                type.equals("SHA256") ||
                type.contains("_WITH_SALT");
    }

    /**
     * Shows a warning dialog for irreversible encryption types.
     *
     * @param encryptionType The type of encryption selected.
     * @return True if the user chooses to proceed, false otherwise.
     */
    private boolean showIrreversibleWarning(String encryptionType) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("⚠️ Внимание: необратимое шифрование");
        dialog.setHeaderText("Метод \"" + encryptionType + "\" необратим!");
        dialog.setContentText(
                "Вы не сможете восстановить исходный пароль после сохранения.\n" +
                        "Этот метод подходит только для проверки (например, при входе на сайт),\n" +
                        "но не для хранения паролей, которые нужно потом показать.\n" +
                        "Продолжить?"
        );

        // --- Apply style ---
        String userTheme = (currentUser != null && currentUser.getTheme() != null) ? currentUser.getTheme() : "dark";
        String userFontFamily = (currentUser != null && currentUser.getFontFamily() != null) ? currentUser.getFontFamily() : null;
        String themePath = MainController.THEMES_MAP.get(userTheme);
        if (themePath != null) {
            java.net.URL resourceURL = getClass().getResource(themePath);
            if (resourceURL != null) {
                dialog.getDialogPane().getStylesheets().add(resourceURL.toExternalForm());
            }
        }
        if (userFontFamily != null) {
            dialog.getDialogPane().setStyle("-fx-font-family: \"" + userFontFamily + "\", \"Inter\", sans-serif;");
        }
        // --- End style ---

        ButtonType yesButton = new ButtonType("Да, понимаю риск", ButtonBar.ButtonData.OK_DONE);
        ButtonType noButton = new ButtonType("Нет, отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(yesButton, noButton);

        dialog.initOwner((Stage) entryRoot.getScene().getWindow());
        dialog.initModality(Modality.WINDOW_MODAL);

        Optional<ButtonType> result = dialog.showAndWait();
        return result.orElse(noButton) == yesButton;
    }
}