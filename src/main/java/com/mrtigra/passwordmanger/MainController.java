package com.mrtigra.passwordmanger;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;
import static java.util.Objects.requireNonNull;

/**
 * Controller for the main application window.
 * Manages the display and interaction with password entries in a TableView,
 * handles adding, editing, deleting, importing, and exporting entries.
 * It also manages user settings like theme and font, and provides logout functionality.
 */
public class MainController {
    private static final Logger logger = LogManager.getLogger(MainController.class);

    @FXML private BorderPane mainRoot;
    @FXML private TableView<PasswordEntry> passwordTable;
    @FXML private TableColumn<PasswordEntry, String> colTitle;
    @FXML private TableColumn<PasswordEntry, String> colUsername;
    @FXML private TableColumn<PasswordEntry, String> colUrl;
    @FXML private TableColumn<PasswordEntry, String> colNotes;
    @FXML private TableColumn<PasswordEntry, Void> colActions;

    @FXML private Button btnAddEntry;
    @FXML private Button btnEditEntry;
    @FXML private Button btnDeleteEntry;

    private ObservableList<PasswordEntry> passwordEntries = FXCollections.observableArrayList();
    private User currentUser;
    private byte[] masterKey; // 🔑 Master key is stored in memory only

    public static final Map<String, String> THEMES_MAP = Map.of(
            "light", "/css/light-theme.css",
            "dark", "/css/dark-theme.css"
    );

    /**
     * Initializes the controller. Sets up the TableView columns, the "Show Password" button
     * in the actions column, and adds listeners for table selection changes.
     */
    @FXML
    public void initialize() {
        colTitle.setCellValueFactory(cell -> cell.getValue().titleProperty());
        colUsername.setCellValueFactory(cell -> cell.getValue().usernameProperty());
        colUrl.setCellValueFactory(cell -> cell.getValue().urlProperty());
        colNotes.setCellValueFactory(cell -> cell.getValue().notesProperty());

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button showPasswordButton = new Button("Показать пароль");
            {
                showPasswordButton.setOnAction(e -> {
                    PasswordEntry entry = getTableRow().getItem();
                    if (entry != null) {
                        showPassword(entry); // ✅ Just call the method that shows the dialog
                    }
                });
                showPasswordButton.getStyleClass().add("table-cell-action-button");
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : showPasswordButton);
            }
        });

        passwordTable.getSelectionModel().selectedItemProperty().addListener((obs, old, ne) -> {
            btnEditEntry.setDisable(ne == null);
            btnDeleteEntry.setDisable(ne == null);
        });
    }

    /**
     * Shows the password for a selected entry in a dialog.
     * Decrypts the password using the entry's stored encryption method and displays it.
     *
     * @param entry The password entry whose password is to be shown.
     */
    private void showPassword(PasswordEntry entry) {
        String encryptedValue = entry.getEncryptedPassword();
        String type = entry.getEncryptionType();
        String key = entry.getKey();
        String salt = entry.getSalt();
        boolean plain = entry.isPlainText();

        // First, decrypt using EncryptionService (if possible)
        String decrypted;
        try {
            decrypted = EncryptionService.decrypt(encryptedValue, type, key, salt, plain);
        } catch (Exception e) {
            logger.error("Decryption error", e);
            decrypted = "[Decryption failed: " + e.getMessage() + "]";
        }

        // Show the result
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Password for " + entry.getTitle());
        dialog.setHeaderText(null);
        dialog.setContentText(decrypted);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.OK);
        dialog.initOwner(mainRoot.getScene().getWindow());

        // Apply style (as in handleLogout)
        String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
        String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
        String path = MainController.THEMES_MAP.get(theme);
        if (path != null) {
            java.net.URL url = getClass().getResource(path);
            if (url != null) dialog.getDialogPane().getStylesheets().add(url.toExternalForm());
        }
        if (fontFamily != null) // Use the fontFamily variable
            dialog.getDialogPane().setStyle("-fx-font-family: \"" + fontFamily + "\", sans-serif");

        dialog.showAndWait();
    }

    /**
     * Sets the current user and master key after successful login.
     * Loads the saved password entries.
     *
     * @param user      The logged-in user.
     * @param masterKey The master key decrypted using the user's password.
     */
    // 🔑 Sets user and master key after successful login
    public void setUserData(User user, byte[] masterKey) {
        this.currentUser = user;
        this.masterKey = masterKey;
        logger.info("User data and master key loaded for: {}", user.getLogin());
        Platform.runLater(() -> {
            if (mainRoot.getScene() != null) {
                applyUserFont();
                applyUserTheme();
            }
        });
        loadPasswords();
    }

    /**
     * Loads password entries from the encrypted storage file using the master key.
     */
    private void loadPasswords() {
        try {
            passwordEntries.clear();
            List<PasswordEntry> loaded = StorageService.loadEntries(masterKey);
            passwordEntries.addAll(loaded);
            passwordTable.setItems(passwordEntries);
            logger.info("Loaded {} password entries.", passwordEntries.size());
        } catch (IOException e) {
            logger.error("Failed to load entries: {}", e.getMessage(), e);
            // Apply style to the alert
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Load Failed", "Could not load password entries.", Alert.AlertType.ERROR, themePath, fontFamily);
        }
    }

    /**
     * Opens the dialog to add a new password entry.
     */
    @FXML public void addNewEntry() { openEntryDialog(null); }

    /**
     * Opens the dialog to edit the currently selected password entry.
     * Shows a warning if no entry is selected.
     */
    @FXML public void editSelectedEntry() {
        PasswordEntry sel = passwordTable.getSelectionModel().getSelectedItem();
        if (sel != null) openEntryDialog(sel);
        else {
            // Apply style to the alert
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Warning", "No Selection", "Select an entry to edit.", Alert.AlertType.WARNING, themePath, fontFamily);
        }
    }

    /**
     * Deletes the currently selected password entry after user confirmation.
     */
    @FXML
    public void deleteSelectedEntry() {
        PasswordEntry sel = passwordTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;

        // Apply style to confirmation
        String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
        String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
        String themePath = MainController.THEMES_MAP.get(theme);
        if (WindowUtils.showConfirmation("Confirm", "Delete Entry?", "Delete '" + sel.getTitle() + "'?", themePath, fontFamily)) {
            passwordEntries.remove(sel);
            try {
                StorageService.saveEntries(passwordEntries, masterKey);
                logger.info("Deleted entry: {}", sel.getTitle());
            } catch (IOException e) {
                logger.error("Save failed after deletion: {}", e.getMessage(), e);
                passwordEntries.add(sel); // rollback
                // Apply style to the alert
                WindowUtils.showAlert("Error", "Delete Failed", "Could not save changes.", Alert.AlertType.ERROR, themePath, fontFamily);
            }
        }
    }


    /**
     * Opens the settings dialog.
     */
    @FXML
    public void openSettings() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/settings.fxml"));
            Parent root = loader.load();
            Scene scene = new Scene(root);

            Stage stage = new Stage();
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null; // Get font
            String path = THEMES_MAP.getOrDefault(theme, THEMES_MAP.get("dark"));
            java.net.URL url = getClass().getResource(path);
            if (url != null) scene.getStylesheets().add(url.toExternalForm());
            if (fontFamily != null) // Apply font
                scene.getRoot().setStyle("-fx-font-family: \"" + fontFamily + "\", sans-serif");

            stage.setScene(scene);
            stage.initOwner((Stage) mainRoot.getScene().getWindow());
            stage.initStyle(StageStyle.UNDECORATED);
            SettingsController ctrl = loader.getController();
            ctrl.setMainController(this);
            ctrl.setCurrentUserAndService(currentUser, new UserService());
            WindowUtils.makeDraggable(stage, root);
            stage.showAndWait();
            Platform.runLater(() -> {
                applyUserFont();
                applyUserTheme();
            });
        } catch (IOException e) {
            logger.error("Failed to open settings: {}", e.getMessage(), e);
            // Apply style to the alert
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Settings Failed", "Could not open settings.", Alert.AlertType.ERROR, themePath, fontFamily);
        }
    }

    /**
     * Exports the current password entries to a JSON file.
     * The exported file contains the *processed* passwords (e.g., encrypted, hashed, or plain text).
     */
    @FXML
    public void exportPasswords() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export Entries");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        File f = fc.showSaveDialog(mainRoot.getScene().getWindow());
        if (f != null) {
            try {
                // ⚠️ Export to OPEN JSON - only if the user understands the risks
                List<PasswordEntryData> data = passwordEntries.stream()
                        .map(PasswordEntry::toData)
                        .toList();
                String json = new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(data);
                Files.writeString(f.toPath(), json);
                logger.info("Exported {} entries to: {}", passwordEntries.size(), f.getAbsolutePath());
                // Apply style to the alert
                String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
                String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
                String themePath = MainController.THEMES_MAP.get(theme);
                WindowUtils.showAlert("Success", "Export OK", "Exported to:\n" + f.getAbsolutePath(), Alert.AlertType.INFORMATION, themePath, fontFamily);
            } catch (Exception e) {
                logger.error("Export failed: {}", e.getMessage(), e);
                // Apply style to the alert
                String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
                String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
                String themePath = MainController.THEMES_MAP.get(theme);
                WindowUtils.showAlert("Error", "Export Failed", e.getMessage(), Alert.AlertType.ERROR, themePath, fontFamily);
            }
        }
    }

    /**
     * Imports password entries from a JSON file.
     * Merges the imported entries with the existing ones, skipping duplicates.
     */
    @FXML
    public void importPasswords() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Import Entries");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        File f = fc.showOpenDialog(mainRoot.getScene().getWindow());
        if (f != null && f.exists()) {
            try {
                String json = Files.readString(f.toPath());
                List<PasswordEntryData> data = new com.google.gson.Gson().fromJson(json,
                        com.google.gson.reflect.TypeToken.getParameterized(List.class, PasswordEntryData.class).getType());
                List<PasswordEntry> imported = data.stream().map(PasswordEntry::fromData).toList();
                List<PasswordEntry> unique = new ArrayList<>();
                int dup = 0;
                for (PasswordEntry e : imported) {
                    boolean exists = passwordEntries.stream().anyMatch(
                            ex -> ex.getTitle().equals(e.getTitle()) && ex.getUsername().equals(e.getUsername())
                    );
                    if (exists) dup++; else unique.add(e);
                }
                if (unique.isEmpty()) {
                    // Apply style to the alert
                    String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
                    String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
                    String themePath = MainController.THEMES_MAP.get(theme);
                    WindowUtils.showAlert("Info", "No New Entries", "All entries were duplicates (" + dup + ").", Alert.AlertType.INFORMATION, themePath, fontFamily);
                    return;
                }
                passwordEntries.addAll(unique);
                StorageService.saveEntries(passwordEntries, masterKey);
                logger.info("Imported {} entries ({} duplicates skipped).", unique.size(), dup);
                // Apply style to the alert
                String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
                String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
                String themePath = MainController.THEMES_MAP.get(theme);
                WindowUtils.showAlert("Success", "Import OK",
                        "Imported " + unique.size() + " new entries.\n(" + dup + " duplicates skipped.)", Alert.AlertType.INFORMATION, themePath, fontFamily);
            } catch (Exception e) {
                logger.error("Import failed: {}", e.getMessage(), e);
                // Apply style to the alert
                String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
                String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
                String themePath = MainController.THEMES_MAP.get(theme);
                WindowUtils.showAlert("Error", "Import Failed", e.getMessage(), Alert.AlertType.ERROR, themePath, fontFamily);
            }
        }
    }

    /**
     * Logs out the current user and returns to the login screen.
     * Asks for confirmation before logging out.
     */
    @FXML
    public void handleLogout() {
        // Apply style to confirmation
        String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
        String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
        String themePath = MainController.THEMES_MAP.get(theme);
        if (WindowUtils.showConfirmation("Confirm Logout", "Log out?", "Are you sure?", themePath, fontFamily)) {
            Stage current = (Stage) mainRoot.getScene().getWindow();
            double w = current.getWidth(), h = current.getHeight();
            current.close();
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
                Parent root = loader.load();
                Scene scene = new Scene(root, w, h);
                String loginTheme = (currentUser != null) ? currentUser.getTheme() : "dark";
                String loginFontFamily = (currentUser != null) ? currentUser.getFontFamily() : null; // Get font
                String loginPath = THEMES_MAP.getOrDefault(loginTheme, THEMES_MAP.get("dark"));
                java.net.URL url = getClass().getResource(loginPath);
                if (url != null) scene.getStylesheets().add(url.toExternalForm());
                if (loginFontFamily != null) // Apply font
                    scene.getRoot().setStyle("-fx-font-family: \"" + loginFontFamily + "\", sans-serif");
                Stage loginStage = new Stage();
                loginStage.setScene(scene);
                loginStage.setTitle("Password Manager - Login");
                loginStage.initStyle(StageStyle.UNDECORATED);
                WindowUtils.makeDraggable(loginStage, root);
                loginStage.show();
            } catch (IOException e) {
                logger.error("Failed to reopen login: {}", e.getMessage(), e);
            }
        }
    }


    /**
     * Opens the dialog to add or edit a password entry.
     *
     * @param entry The entry to edit, or null if adding a new one.
     */
    private void openEntryDialog(PasswordEntry entry) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/entry.fxml"));
            Parent root = loader.load();
            Scene scene = new Scene(root);

            Stage stage = new Stage();
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null; // Get font
            String path = THEMES_MAP.getOrDefault(theme, THEMES_MAP.get("dark"));
            java.net.URL url = getClass().getResource(path);
            if (url != null) scene.getStylesheets().add(url.toExternalForm());
            if (fontFamily != null) // Apply font
                scene.getRoot().setStyle("-fx-font-family: \"" + fontFamily + "\", sans-serif");

            stage.setScene(scene);
            stage.setTitle(entry != null ? "Edit Entry" : "Add Entry");
            stage.initOwner((Stage) mainRoot.getScene().getWindow());
            stage.initStyle(StageStyle.UNDECORATED);
            EntryController ctrl = loader.getController();
            ctrl.setMainController(this);
            ctrl.setUserData(currentUser);
            ctrl.setEntryData(entry, masterKey); // ← pass master key for secure saving
            WindowUtils.makeDraggable(stage, root);
            stage.showAndWait();
        } catch (IOException e) {
            logger.error("Failed to open entry dialog: {}", e.getMessage(), e);
            // Apply style to the alert
            String userTheme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String userFontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(userTheme);
            WindowUtils.showAlert("Error", "Dialog Failed", "Could not open entry form.", Alert.AlertType.ERROR, themePath, userFontFamily);
        }
    }

    /**
     * Gets the observable list of password entries.
     *
     * @return The list of password entries.
     */
    public ObservableList<PasswordEntry> getPasswordEntries() {
        return passwordEntries;
    }

    /**
     * Saves the list of password entries to the encrypted storage file using the master key.
     *
     * @param entries The list of entries to save.
     */
    public void saveEntries(List<PasswordEntry> entries) {
        try {
            StorageService.saveEntries(entries, masterKey);
            logger.info("Saved {} entries.", entries.size());
        } catch (IOException e) {
            logger.error("Failed to save entries: {}", e.getMessage(), e);
            // Apply style to the alert
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Save Failed", "Could not save changes.", Alert.AlertType.ERROR, themePath, fontFamily);
        }
    }

    /**
     * Refreshes the password table by reloading entries from storage.
     */
    public void refreshTable() {
        loadPasswords();
    }

    /**
     * Applies the user's selected theme to the main window's scene.
     */
    void applyUserTheme() {
        Scene scene = mainRoot.getScene();
        if (scene == null) return;
        scene.getStylesheets().clear();
        String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
        String path = THEMES_MAP.getOrDefault(theme, THEMES_MAP.get("dark"));
        java.net.URL url = getClass().getResource(path);
        if (url != null) {
            scene.getStylesheets().add(url.toExternalForm());
            logger.info("Applied theme: {}", theme);
        }
    }

    /**
     * Applies the user's selected font to the main window's root layout.
     */
    void applyUserFont() {
        if (currentUser != null && currentUser.getFontFamily() != null) {
            mainRoot.setStyle("-fx-font-family: \"" + currentUser.getFontFamily() + "\", sans-serif;");
        }
    }

    @FXML private void minimizeWindow() { WindowUtils.minimize((Stage) mainRoot.getScene().getWindow()); }
    @FXML private void maximizeWindow() { WindowUtils.toggleMaximize((Stage) mainRoot.getScene().getWindow()); }
    @FXML private void closeWindow() { WindowUtils.close((Stage) mainRoot.getScene().getWindow(), currentUser); }
}