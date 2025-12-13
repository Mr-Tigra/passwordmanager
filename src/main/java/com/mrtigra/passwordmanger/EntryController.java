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
 * Контроллер для диалогового окна создания/редактирования записи.
 * Обрабатывает пользовательский ввод для создания или изменения записи пароля,
 * включая заголовок, имя пользователя, пароль, URL, заметки и настройки шифрования.
 * Также управляет генерацией паролей и обновлением интерфейса в зависимости от выбранного типа шифрования.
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

    // --- Новые элементы FXML для генерации пароля ---
    @FXML
    private Slider passwordLengthSlider;
    @FXML
    private Label passwordLengthLabel;

    // --- Ссылки на другие компоненты ---
    private MainController mainController;
    private User currentUser;
    private PasswordEntry entryToEdit;
    private byte[] masterKey; // Поле для хранения мастер-ключа для шифрования/расшифровки

    /**
     * Инициализирует контроллер. Настраивает комбобокс типа шифрования,
     * добавляет слушатели для обновления интерфейса и настраивает ползунок генератора паролей.
     */
    public void initialize() {
        // Заполнить комбобокс типов шифрования
        encryptionTypeCombo.getItems().addAll(
                "BASE64", "MD5", "SHA1", "SHA256", "FEISTEL",
                "WITH_SALT", "MD5_WITH_SALT", "SHA1_WITH_SALT", "SHA256_WITH_SALT", "PLAIN_TEXT"
        );
        encryptionTypeCombo.getSelectionModel().selectFirst(); // Выбрать первый вариант по умолчанию
        // Добавить слушатель для обновления видимости полей ключа/соли в зависимости от выбора
        encryptionTypeCombo.setOnAction(event -> updateKeySaltVisibility());

        // Инициализировать ползунок длины пароля
        passwordLengthSlider.setMin(12);
        passwordLengthSlider.setMax(32);
        passwordLengthSlider.setValue(12); // Значение по умолчанию
        passwordLengthSlider.setBlockIncrement(1); // Размер шага
        passwordLengthSlider.setMajorTickUnit(5);
        passwordLengthSlider.setMinorTickCount(0);
        passwordLengthSlider.setSnapToPixel(true);
        passwordLengthSlider.setShowTickMarks(true);
        passwordLengthSlider.setShowTickLabels(true);
        // Добавить слушатель для обновления метки при изменении значения ползунка
        passwordLengthSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            passwordLengthLabel.setText("Длина пароля: " + newVal.intValue());
        });
        passwordLengthLabel.setText("Длина пароля: " + (int) passwordLengthSlider.getValue());

        // Сгенерировать случайный ключ и соль (для совместимости, хотя не используются для шифрования здесь)
        generateRandomKey();
        generateRandomSalt();
    }

    /**
     * Устанавливает ссылку на главный контроллер.
     *
     * @param controller Экземпляр главного контроллера.
     */
    public void setMainController(MainController controller) {
        this.mainController = controller;
    }

    /**
     * Устанавливает данные текущего пользователя.
     *
     * @param user Текущий пользователь.
     */
    public void setUserData(User user) {
        this.currentUser = user;
    }

    /**
     * Устанавливает данные для записи, которую редактируют или готовят для создания.
     * Этот метод также требует мастер-ключ для шифрования пароля перед сохранением.
     *
     * @param entry     Существующая запись для редактирования или null для новой записи.
     * @param masterKey Мастер-ключ, используемый для шифрования пароля.
     */
    public void setEntryData(PasswordEntry entry, byte[] masterKey) {
        this.entryToEdit = entry;
        this.masterKey = masterKey;
        if (entry != null) {
            // Заполнить поля данными из существующей записи
            titleField.setText(entry.getTitle());
            usernameField.setText(entry.getUsername());
            urlField.setText(entry.getUrl());
            notesArea.setText(entry.getNotes());
            // Установить тип шифрования в ComboBox
            encryptionTypeCombo.getSelectionModel().select(entry.getEncryptionType());
            keyField.setText(entry.getKey());
            saltField.setText(entry.getSalt());
            plainTextCheckBox.setSelected(entry.isPlainText());
            javafx.application.Platform.runLater(() -> {
                updateKeySaltVisibility();
            });
        } else {
            generateRandomKey();
            generateRandomSalt();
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

    // --- Обработчики кнопок ---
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
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Validation", "Заголовок и имя пользователя обязательны.", Alert.AlertType.WARNING, themePath, fontFamily);
            return;
        }
        if (password.isEmpty() && !"PLAIN_TEXT".equals(encryptionType)) {
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Validation", "Пароль обязателен.", Alert.AlertType.WARNING, themePath, fontFamily);
            return;
        }

        try {
            String processedPassword = EncryptionService.encrypt(password, encryptionType, key, salt, isPlainText);
            PasswordEntry entry;
            if (entryToEdit != null) {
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
                String id = java.util.UUID.randomUUID().toString();
                entry = new PasswordEntry(id, title, username, processedPassword, url, notes, encryptionType, key, salt, isPlainText);
            }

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

            mainController.saveEntries(entries);
            Stage stage = (Stage) saveButton.getScene().getWindow();
            stage.close();
            mainController.refreshTable();
        } catch (Exception e) {
            logger.error("Сохранение не удалось", e);
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Сохранение не удалось", e.getMessage(), Alert.AlertType.ERROR, themePath, fontFamily);
        }
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }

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
        logger.info("Сгенерирован новый пароль длиной: {}.", length);
    }

    // --- Вспомогательные методы ---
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

    // Метод для обновления видимости полей Ключ/Соль - теперь условный
    @FXML
    private void updateKeySaltVisibility() {
        String selectedType = encryptionTypeCombo.getSelectionModel().getSelectedItem();
        if (selectedType == null) return;

        // Ключ нужен для FEISTEL
        boolean keyVisible = "FEISTEL".equals(selectedType);
        // Соль нужна для всех типов, содержащих "_WITH_SALT" ИЛИ равных "WITH_SALT"
        boolean saltVisible = selectedType.contains("_WITH_SALT") || "WITH_SALT".equals(selectedType);
        // Ползунок нужен только для PLAIN_TEXT (хотя генерация здесь напрямую не применяется)
        boolean sliderVisible = "PLAIN_TEXT".equals(selectedType);

        keyField.setVisible(keyVisible);
        keyField.setManaged(keyVisible);
        saltField.setVisible(saltVisible);
        saltField.setManaged(saltVisible);
        passwordLengthSlider.setVisible(sliderVisible);
        passwordLengthSlider.setManaged(sliderVisible);
        passwordLengthLabel.setVisible(sliderVisible);
        passwordLengthLabel.setManaged(sliderVisible);

        // Проверить, является ли выбранный тип необратимым
        if (isIrreversibleType(selectedType)) {
            // Показать предупреждение асинхронно, чтобы не блокировать инициализацию интерфейса
            javafx.application.Platform.runLater(() -> {
                boolean proceed = showIrreversibleWarning(selectedType);
                if (!proceed) {
                    // Откатить выбор к предыдущему типу
                    String previousType = entryToEdit != null ? entryToEdit.getEncryptionType() : "BASE64";
                    encryptionTypeCombo.getSelectionModel().select(previousType);
                    updateKeySaltVisibility(); // Рекурсивно обновить интерфейс
                }
            });
        }
    }

    /**
     * Проверяет, является ли данный тип шифрования необратимым (например, хеш-функции).
     *
     * @param type Тип шифрования для проверки.
     * @return True, если тип необратим, иначе false.
     */
    private boolean isIrreversibleType(String type) {
        return type.equals("MD5") ||
                type.equals("SHA1") ||
                type.equals("SHA256") ||
                type.contains("_WITH_SALT");
    }

    /**
     * Показывает диалоговое предупреждение для необратимых типов шифрования.
     *
     * @param encryptionType Тип шифрования, который выбран.
     * @return True, если пользователь выбирает продолжить, иначе false.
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

        ButtonType yesButton = new ButtonType("Да, понимаю риск", ButtonBar.ButtonData.OK_DONE);
        ButtonType noButton = new ButtonType("Нет, отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(yesButton, noButton);

        dialog.initOwner((Stage) entryRoot.getScene().getWindow());
        dialog.initModality(Modality.WINDOW_MODAL);

        Optional<ButtonType> result = dialog.showAndWait();
        return result.orElse(noButton) == yesButton;
    }
}