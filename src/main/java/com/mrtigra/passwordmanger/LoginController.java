package com.mrtigra.passwordmanger;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.Base64;

/**
 * Controller for the login and registration screen.
 * Handles user input for login and registration, including password verification
 * and master key derivation/encryption. It also manages the transition to the main application window.
 */
public class LoginController {
    private static final Logger logger = LogManager.getLogger(LoginController.class);

    @FXML private TextField loginField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Button registerButton;
    @FXML private Label messageLabel;
    @FXML private BorderPane loginRoot;

    private UserService userService;
    private User currentUser;

    /**
     * Initializes the controller by creating a new instance of UserService.
     */
    @FXML
    public void initialize() {
        this.userService = new UserService();
    }

    /**
     * Handles the login button click.
     * Authenticates the user based on the provided login and password.
     * If successful, opens the main application window.
     */
    @FXML
    private void handleLogin() {
        String login = loginField.getText();
        String password = passwordField.getText();
        logger.info("Login attempt for user: {}", login);

        if (login.isEmpty() || password.isEmpty()) {
            showMessage("Please enter login and password.");
            return;
        }

        try {
            currentUser = userService.authenticateUser(login, password);
            if (currentUser != null) {
                showMessage("Login successful!");
                openMainWindow(password);
                try {
                    StorageService.saveGlobalDefaultTheme(currentUser.getTheme());
                } catch (IOException e) {
                    logger.warn("Could not save global theme: {}", e.getMessage());
                }
            } else {
                showMessage("Invalid login or password.");
            }
        } catch (UserNotFoundException e) {
            showMessage("No user found. Please register first.");
        } catch (IOException e) {
            logger.error("IO error during login", e);
            showMessage("Error loading user data.");
        } catch (Exception e) {
            logger.error("Unexpected error", e);
            showMessage("An unexpected error occurred.");
        }
    }

    /**
     * Handles the register button click.
     * Registers a new user with the provided login and password.
     * Generates a master key, encrypts it with the password, and saves the user data.
     */
    @FXML
    private void handleRegister() {
        String login = loginField.getText();
        String password = passwordField.getText();
        logger.info("Registration attempt for user: {}", login);

        if (login.isEmpty() || password.isEmpty()) {
            showMessage("Please enter login and password.");
            return;
        }

        try {
            if (userService.doesUserExist()) {
                showMessage("A user is already registered.");
                return;
            }
            // Registration - generate master key
            byte[] salt = UserService.generateSalt(); // or use UserService.generateSalt()
            byte[] masterKey = CryptoService.generateMasterKey();
            String encryptedMasterKey = CryptoService.encryptMasterKey(masterKey, password, salt);
            currentUser = new User(
                    login,
                    Base64.getEncoder().encodeToString(UserService.pbkdf2(password.toCharArray(), salt)),
                    Base64.getEncoder().encodeToString(salt),
                    "AES",
                    "HandSansUI", // Default font on registration
                    "dark",
                    encryptedMasterKey // ← new field
            );
            userService.saveUser(currentUser);
            StorageService.saveEntries(new java.util.ArrayList<>(), masterKey); // initialize empty file
            showMessage("Registration successful!");
        } catch (Exception e) {
            logger.error("Registration failed", e);
            showMessage("Error during registration.");
        }
    }

    /**
     * Opens the main application window after successful login.
     * Decrypts the user's master key using the provided master password.
     * Applies the user's theme and font settings to the main window.
     *
     * @param masterPassword The master password used to decrypt the master key.
     */
    private void openMainWindow(String masterPassword) {
        try {
            Stage loginStage = (Stage) loginButton.getScene().getWindow();
            loginStage.close();

            byte[] salt = Base64.getDecoder().decode(currentUser.getSalt());
            byte[] masterKey = CryptoService.decryptMasterKey(currentUser.getEncryptedMasterKey(), masterPassword, salt);

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
            Parent root = loader.load();
            MainController mainController = loader.getController();
            mainController.setUserData(currentUser, masterKey);

            Stage mainStage = new Stage();
            mainStage.setScene(new Scene(root));

            // Apply theme and font to the main window on login
            String userTheme = currentUser.getTheme();
            String userFontFamily = currentUser.getFontFamily();
            String themePath = MainController.THEMES_MAP.get(userTheme);
            if (themePath != null) {
                mainStage.getScene().getStylesheets().add(getClass().getResource(themePath).toExternalForm());
            }
            if (userFontFamily != null) {
                // Apply font to the root element of the scene
                mainStage.getScene().getRoot().setStyle("-fx-font-family: \"" + userFontFamily + "\", \"Inter\", sans-serif;");
            }

            mainStage.setTitle("Password Manager");
            mainStage.initStyle(StageStyle.UNDECORATED);
            WindowUtils.makeDraggable(mainStage, root);
            mainStage.show();
        } catch (Exception e) {
            logger.error("Failed to open main window", e);
            showMessage("Failed to open main window.");
        }
    }

    /**
     * Updates the message label with the provided text.
     *
     * @param message The message to display.
     */
    private void showMessage(String message) {
        messageLabel.setText(message);
    }

    @FXML private void minimizeLoginWindow() { WindowUtils.minimize((Stage) loginRoot.getScene().getWindow()); }
    @FXML private void maximizeLoginWindow() { WindowUtils.toggleMaximize((Stage) loginRoot.getScene().getWindow()); }
    @FXML private void closeLoginWindow() { WindowUtils.close((Stage) loginRoot.getScene().getWindow(), null); }
}