package com.mrtigra.passwordmanger;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.util.*;
import static java.util.Objects.requireNonNull;

/**
 * Контроллер для главного окна приложения.
 * Управляет отображением и взаимодействием с записями паролей в TableView,
 * обрабатывает добавление, редактирование, удаление, импорт и экспорт записей.
 * Также управляет пользовательскими настройками, такими как тема и шрифт, и предоставляет функциональность выхода.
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
    private byte[] masterKey;

    public static final Map<String, String> THEMES_MAP = Map.of(
            "light", "/css/light-theme.css",
            "dark", "/css/dark-theme.css"
    );

    /**
     * Инициализирует контроллер. Настраивает столбцы TableView, кнопку "Копировать"
     * в столбце действий и добавляет слушатели для изменений выделения в таблице.
     */
    @FXML
    public void initialize() {
        colTitle.setCellValueFactory(cell -> cell.getValue().titleProperty());
        colUsername.setCellValueFactory(cell -> cell.getValue().usernameProperty());
        colUrl.setCellValueFactory(cell -> cell.getValue().urlProperty());
        colNotes.setCellValueFactory(cell -> cell.getValue().notesProperty());

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button showPasswordButton = new Button("Копировать");
            {
                showPasswordButton.setOnAction(e -> {
                    PasswordEntry entry = getTableRow().getItem();
                    if (entry != null) {
                        showPassword(entry);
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
     * Копирует пароль для выбранной записи в диалоговом окне.
     * Расшифровывает пароль с использованием сохраненного метода шифрования записи отображает его и копирует.
     *
     * @param entry Запись пароля, чей пароль нужно скопировать.
     */
    private void showPassword(PasswordEntry entry) {
        String encryptedValue = entry.getEncryptedPassword();
        String type = entry.getEncryptionType();
        String key = entry.getKey();
        String salt = entry.getSalt();
        boolean plain = entry.isPlainText();

        String decrypted;
        try {
            decrypted = EncryptionService.decrypt(encryptedValue, type, key, salt, plain);
        } catch (Exception e) {
            logger.error("Ошибка расшифровки", e);
            decrypted = "[Расшифровка не удалась: " + e.getMessage() + "]";
        }

        Clipboard clipboard = Clipboard.getSystemClipboard();
        ClipboardContent content = new ClipboardContent();
        content.putString(decrypted);
        clipboard.setContent(content);

        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Успешно скопирован пароль для " + entry.getTitle());
        dialog.setHeaderText(null);
        dialog.setContentText(decrypted);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.OK);
        dialog.initOwner(mainRoot.getScene().getWindow());

        String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
        String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
        String path = MainController.THEMES_MAP.get(theme);
        if (path != null) {
            URL url = getClass().getResource(path);
            if (url != null) dialog.getDialogPane().getStylesheets().add(url.toExternalForm());
        }
        if (fontFamily != null)
            dialog.getDialogPane().setStyle("-fx-font-family: \"" + fontFamily + "\", sans-serif");
        dialog.showAndWait();
    }


    /**
     * Устанавливает текущего пользователя и мастер-ключ после успешного входа.
     * Загружает сохраненные записи паролей.
     *
     * @param user      Вошедший пользователь.
     * @param masterKey Мастер-ключ, расшифрованный с использованием пароля пользователя.
     */
    public void setUserData(User user, byte[] masterKey) {
        this.currentUser = user;
        this.masterKey = masterKey;
        logger.info("Пользовательские данные и мастер-ключ загружены для: {}", user.getLogin());
        Platform.runLater(() -> {
            if (mainRoot.getScene() != null) {
                applyUserFont();
                applyUserTheme();
            }
        });
        loadPasswords();
    }

    /**
     * Загружает записи паролей из зашифрованного файла хранилища с использованием мастер-ключа.
     */
    private void loadPasswords() {
        try {
            passwordEntries.clear();
            List<PasswordEntry> loaded = StorageService.loadEntries(masterKey);
            passwordEntries.addAll(loaded);
            passwordTable.setItems(passwordEntries);
            logger.info("Загружено {} записей паролей.", passwordEntries.size());
        } catch (IOException e) {
            logger.error("Не удалось загрузить записи: {}", e.getMessage(), e);
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Загрузка не удалась", "Не удалось загрузить записи паролей.", Alert.AlertType.ERROR, themePath, fontFamily);
        }
    }

    /**
     * Открывает диалог для добавления новой записи пароля.
     */
    @FXML public void addNewEntry() { openEntryDialog(null); }

    /**
     * Открывает диалог для редактирования текущей выбранной записи пароля.
     * Показывает предупреждение, если запись не выбрана.
     */
    @FXML public void editSelectedEntry() {
        PasswordEntry sel = passwordTable.getSelectionModel().getSelectedItem();
        if (sel != null) openEntryDialog(sel);
        else {
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Warning", "Нет выделения", "Выберите запись для редактирования.", Alert.AlertType.WARNING, themePath, fontFamily);
        }
    }

    /**
     * Удаляет текущую выбранную запись пароля после подтверждения пользователя.
     */
    @FXML
    public void deleteSelectedEntry() {
        PasswordEntry sel = passwordTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;

        String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
        String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
        String themePath = MainController.THEMES_MAP.get(theme);
        if (WindowUtils.showConfirmation("Подтвердить", "Удалить запись?", "Удалить '" + sel.getTitle() + "'?", themePath, fontFamily)) {
            passwordEntries.remove(sel);
            try {
                StorageService.saveEntries(passwordEntries, masterKey);
                logger.info("Удалена запись: {}", sel.getTitle());
            } catch (IOException e) {
                logger.error("Сохранение не удалось после удаления: {}", e.getMessage(), e);
                passwordEntries.add(sel);
                WindowUtils.showAlert("Error", "Удаление не удалось", "Не удалось сохранить изменения.", Alert.AlertType.ERROR, themePath, fontFamily);
            }
        }
    }


    /**
     * Открывает диалог настроек.
     */
    @FXML
    public void openSettings() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/settings.fxml"));
            Parent root = loader.load();
            Scene scene = new Scene(root);

            Stage stage = new Stage();
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String path = THEMES_MAP.getOrDefault(theme, THEMES_MAP.get("dark"));
            java.net.URL url = getClass().getResource(path);
            if (url != null) scene.getStylesheets().add(url.toExternalForm());
            if (fontFamily != null)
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
            logger.error("Не удалось открыть настройки: {}", e.getMessage(), e);
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Настройки не удалась", "Не удалось открыть настройки.", Alert.AlertType.ERROR, themePath, fontFamily);
        }
    }

    /**
     * Экспортирует текущие записи паролей в JSON файл.
     * Экспортируемый файл содержит *обработанные* пароли (например, зашифрованные, хешированные или обычный текст).
     */
    @FXML
    public void exportPasswords() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Экспорт записей");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        File f = fc.showSaveDialog(mainRoot.getScene().getWindow());
        if (f != null) {
            try {
                List<PasswordEntryData> data = passwordEntries.stream()
                        .map(PasswordEntry::toData)
                        .toList();
                String json = new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(data);
                Files.writeString(f.toPath(), json);
                logger.info("Экспортировано {} записей в: {}", passwordEntries.size(), f.getAbsolutePath());
                String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
                String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
                String themePath = MainController.THEMES_MAP.get(theme);
                WindowUtils.showAlert("Success", "Экспорт ОК", "Экспортировано в:\n" + f.getAbsolutePath(), Alert.AlertType.INFORMATION, themePath, fontFamily);
            } catch (Exception e) {
                logger.error("Экспорт не удался: {}", e.getMessage(), e);
                String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
                String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
                String themePath = MainController.THEMES_MAP.get(theme);
                WindowUtils.showAlert("Error", "Экспорт не удался", e.getMessage(), Alert.AlertType.ERROR, themePath, fontFamily);
            }
        }
    }

    /**
     * Импортирует записи паролей из JSON файла.
     * Объединяет импортированные записи с существующими, пропуская дубликаты.
     */
    @FXML
    public void importPasswords() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Импорт записей");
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
                    String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
                    String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
                    String themePath = MainController.THEMES_MAP.get(theme);
                    WindowUtils.showAlert("Info", "Нет новых записей", "Все записи были дубликатами (" + dup + ").", Alert.AlertType.INFORMATION, themePath, fontFamily);
                    return;
                }
                passwordEntries.addAll(unique);
                StorageService.saveEntries(passwordEntries, masterKey);
                logger.info("Импортировано {} записей ({} дубликатов пропущено).", unique.size(), dup);
                String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
                String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
                String themePath = MainController.THEMES_MAP.get(theme);
                WindowUtils.showAlert("Success", "Импорт ОК",
                        "Импортировано " + unique.size() + " новых записей.\n(" + dup + " дубликатов пропущено.)", Alert.AlertType.INFORMATION, themePath, fontFamily);
            } catch (Exception e) {
                logger.error("Импорт не удался: {}", e.getMessage(), e);
                String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
                String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
                String themePath = MainController.THEMES_MAP.get(theme);
                WindowUtils.showAlert("Error", "Импорт не удался", e.getMessage(), Alert.AlertType.ERROR, themePath, fontFamily);
            }
        }
    }

    /**
     * Выходит из текущего пользователя и возвращается к экрану входа.
     * Спрашивает подтверждение перед выходом.
     */
    @FXML
    public void handleLogout() {
        String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
        String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
        String themePath = MainController.THEMES_MAP.get(theme);
        if (WindowUtils.showConfirmation("Подтвердить выход", "Выйти?", "Вы уверены?", themePath, fontFamily)) {
            Stage current = (Stage) mainRoot.getScene().getWindow();
            double w = current.getWidth(), h = current.getHeight();
            current.close();
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
                Parent root = loader.load();
                Scene scene = new Scene(root, w, h);
                String loginTheme = (currentUser != null) ? currentUser.getTheme() : "dark";
                String loginFontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
                String loginPath = THEMES_MAP.getOrDefault(loginTheme, THEMES_MAP.get("dark"));
                java.net.URL url = getClass().getResource(loginPath);
                if (url != null) scene.getStylesheets().add(url.toExternalForm());
                if (loginFontFamily != null)
                    scene.getRoot().setStyle("-fx-font-family: \"" + loginFontFamily + "\", sans-serif");
                Stage loginStage = new Stage();
                loginStage.setScene(scene);
                loginStage.setTitle("Password Manager - Login");
                loginStage.initStyle(StageStyle.UNDECORATED);
                WindowUtils.makeDraggable(loginStage, root);
                loginStage.show();
            } catch (IOException e) {
                logger.error("Не удалось снова открыть вход: {}", e.getMessage(), e);
            }
        }
    }


    /**
     * Открывает диалог для добавления или редактирования записи пароля.
     *
     * @param entry Запись для редактирования или null если добавляем новую.
     */
    private void openEntryDialog(PasswordEntry entry) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/entry.fxml"));
            Parent root = loader.load();
            Scene scene = new Scene(root);

            Stage stage = new Stage();
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String path = THEMES_MAP.getOrDefault(theme, THEMES_MAP.get("dark"));
            java.net.URL url = getClass().getResource(path);
            if (url != null) scene.getStylesheets().add(url.toExternalForm());
            if (fontFamily != null)
                scene.getRoot().setStyle("-fx-font-family: \"" + fontFamily + "\", sans-serif");

            stage.setScene(scene);
            stage.setTitle(entry != null ? "Редактировать запись" : "Добавить запись");
            stage.initOwner((Stage) mainRoot.getScene().getWindow());
            stage.initStyle(StageStyle.UNDECORATED);
            EntryController ctrl = loader.getController();
            ctrl.setMainController(this);
            ctrl.setUserData(currentUser);
            ctrl.setEntryData(entry, masterKey);
            WindowUtils.makeDraggable(stage, root);
            stage.showAndWait();
        } catch (IOException e) {
            logger.error("Не удалось открыть диалог записи: {}", e.getMessage(), e);
            String userTheme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String userFontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(userTheme);
            WindowUtils.showAlert("Error", "Диалог не удался", "Не удалось открыть форму записи.", Alert.AlertType.ERROR, themePath, userFontFamily);
        }
    }

    /**
     * Получает наблюдаемый список записей паролей.
     *
     * @return Список записей паролей.
     */
    public ObservableList<PasswordEntry> getPasswordEntries() {
        return passwordEntries;
    }

    /**
     * Сохраняет список записей паролей в зашифрованный файл хранилища с использованием мастер-ключа.
     *
     * @param entries Список записей для сохранения.
     */
    public void saveEntries(List<PasswordEntry> entries) {
        try {
            StorageService.saveEntries(entries, masterKey);
            logger.info("Сохранено {} записей.", entries.size());
        } catch (IOException e) {
            logger.error("Не удалось сохранить записи: {}", e.getMessage(), e);
            String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
            String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
            String themePath = MainController.THEMES_MAP.get(theme);
            WindowUtils.showAlert("Error", "Сохранение не удалось", "Не удалось сохранить изменения.", Alert.AlertType.ERROR, themePath, fontFamily);
        }
    }

    /**
     * Обновляет таблицу паролей, перезагружая записи из хранилища.
     */
    public void refreshTable() {
        loadPasswords();
    }

    /**
     * Применяет выбранную пользователем тему к сцене главного окна.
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
            logger.info("Применена тема: {}", theme);
        }
    }

    /**
     * Применяет выбранный пользователем шрифт к корневому макету главного окна.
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