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
 * Контроллер для экрана входа и регистрации.
 * Обрабатывает пользовательский ввод для входа и регистрации, включая проверку пароля
 * и вывод/шифрование мастер-ключа. Также управляет переходом к главному окну приложения.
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
     * Инициализирует контроллер, создавая новый экземпляр UserService.
     */
    @FXML
    public void initialize() {
        this.userService = new UserService();
    }

    /**
     * Обрабатывает нажатие кнопки входа.
     * Аутентифицирует пользователя на основе предоставленного логина и пароля.
     * При успешном входе открывает главное окно приложения.
     */
    @FXML
    private void handleLogin() {
        String login = loginField.getText();
        String password = passwordField.getText();
        logger.info("Попытка входа для пользователя: {}", login);

        if (login.isEmpty() || password.isEmpty()) {
            showMessage("Пожалуйста, введите логин и пароль.");
            return;
        }

        try {
            currentUser = userService.authenticateUser(login, password);
            if (currentUser != null) {
                showMessage("Вход выполнен успешно!");
                openMainWindow(password);
                try {
                    StorageService.saveGlobalDefaultTheme(currentUser.getTheme());
                } catch (IOException e) {
                    logger.warn("Не удалось сохранить глобальную тему: {}", e.getMessage());
                }
            } else {
                showMessage("Неверный логин или пароль.");
            }
        } catch (UserNotFoundException e) {
            showMessage("Пользователь не найден. Пожалуйста, зарегистрируйтесь сначала.");
        } catch (IOException e) {
            logger.error("Ошибка ввода-вывода во время входа", e);
            showMessage("Ошибка загрузки пользовательских данных.");
        } catch (Exception e) {
            logger.error("Неожиданная ошибка", e);
            showMessage("Произошла неожиданная ошибка.");
        }
    }

    /**
     * Обрабатывает нажатие кнопки регистрации.
     * Регистрирует нового пользователя с указанным логином и паролем.
     * Генерирует мастер-ключ, шифрует его паролем и сохраняет пользовательские данные.
     */
    @FXML
    private void handleRegister() {
        String login = loginField.getText();
        String password = passwordField.getText();
        logger.info("Попытка регистрации для пользователя: {}", login);

        if (login.isEmpty() || password.isEmpty()) {
            showMessage("Пожалуйста, введите логин и пароль.");
            return;
        }

        try {
            if (userService.doesUserExist()) {
                showMessage("Пользователь уже зарегистрирован.");
                return;
            }
            byte[] salt = UserService.generateSalt();
            byte[] masterKey = CryptoService.generateMasterKey();
            String encryptedMasterKey = CryptoService.encryptMasterKey(masterKey, password, salt);
            currentUser = new User(
                    login,
                    Base64.getEncoder().encodeToString(UserService.pbkdf2(password.toCharArray(), salt)),
                    Base64.getEncoder().encodeToString(salt),
                    "AES",
                    "HandSansUI",
                    "dark",
                    encryptedMasterKey
            );
            userService.saveUser(currentUser);
            StorageService.saveEntries(new java.util.ArrayList<>(), masterKey);
            showMessage("Регистрация прошла успешно!");
        } catch (Exception e) {
            logger.error("Регистрация не удалась", e);
            showMessage("Ошибка во время регистрации.");
        }
    }

    /**
     * Открывает главное окно приложения после успешного входа.
     * Расшифровывает мастер-ключ пользователя с помощью предоставленного мастер-пароля.
     * Применяет настройки темы и шрифта пользователя к главному окну.
     *
     * @param masterPassword Мастер-пароль, используемый для расшифровки мастер-ключа.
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
            String userTheme = currentUser.getTheme();
            String userFontFamily = currentUser.getFontFamily();
            String themePath = MainController.THEMES_MAP.get(userTheme);
            if (themePath != null) {
                mainStage.getScene().getStylesheets().add(getClass().getResource(themePath).toExternalForm());
            }
            if (userFontFamily != null) {
                mainStage.getScene().getRoot().setStyle("-fx-font-family: \"" + userFontFamily + "\", \"Inter\", sans-serif;");
            }
            mainStage.setTitle("Password Manager");
            mainStage.initStyle(StageStyle.UNDECORATED);
            WindowUtils.makeDraggable(mainStage, root);
            mainStage.show();
        } catch (Exception e) {
            logger.error("Не удалось открыть главное окно", e);
            showMessage("Не удалось открыть главное окно.");
        }
    }

    /**
     * Обновляет метку сообщения с указанным текстом.
     *
     * @param message Сообщение для отображения.
     */
    private void showMessage(String message) {
        messageLabel.setText(message);
    }

    @FXML private void minimizeLoginWindow() { WindowUtils.minimize((Stage) loginRoot.getScene().getWindow()); }
    @FXML private void maximizeLoginWindow() { WindowUtils.toggleMaximize((Stage) loginRoot.getScene().getWindow()); }
    @FXML private void closeLoginWindow() { WindowUtils.close((Stage) loginRoot.getScene().getWindow(), null); }
}