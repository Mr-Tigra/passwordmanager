package com.mrtigra.passwordmanger;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.scene.text.Font;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.*;
import java.util.Objects;

/**
 * Главный класс приложения для менеджера паролей.
 * Инициализирует приложение, загружает шрифты, применяет глобальную тему и шрифт,
 * и запускает экран входа.
 */
public class MainApp extends Application {

    private static final Logger logger = LogManager.getLogger(MainApp.class);

    /**
     * Список имен шрифтов, загруженных из ресурсов приложения.
     */
    public static List<String> availableFonts = new ArrayList<>();

    private static final Map<String, String> THEMES_MAP = Map.of(
            "light", "/css/light-theme.css",
            "dark", "/css/dark-theme.css"
    );

    /**
     * Запускает приложение JavaFX.
     * Загружает FXML входа, применяет глобальную тему и шрифт, и отображает окно входа.
     *
     * @param primaryStage Основная сцена для этого приложения.
     * @throws Exception Если происходит ошибка во время запуска приложения.
     */
    @Override
    public void start(Stage primaryStage) throws Exception {
        try {
            List<String> loadedFonts = loadApplicationFonts();
            MainApp.availableFonts = loadedFonts;
            logger.info("Загруженные доступные шрифты приложения: {}", loadedFonts);

            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Parent root = fxmlLoader.load();
            Rectangle2D screenBounds = Screen.getPrimary().getVisualBounds();
            double windowWidth = screenBounds.getWidth() * 0.65;
            double windowHeight = screenBounds.getHeight() * 0.65;
            Scene scene = new Scene(root, windowWidth, windowHeight);
            String configTheme = "dark";
            String configFontFamily = "HandSansUI";
            try {
                configTheme = StorageService.loadGlobalDefaultTheme();
                logger.info("Загружена глобальная тема по умолчанию из конфига: {}", configTheme);
            } catch (Exception e) {
                logger.warn("Не удалось загрузить глобальную тему по умолчанию, используется 'dark'. Ошибка: {}", e.getMessage());
            }

            try {
                User tempUser = UserStorageService.loadUser();
                if (tempUser != null && tempUser.getFontFamily() != null) {
                    configFontFamily = tempUser.getFontFamily();
                    logger.info("Загружен глобальный шрифт по умолчанию из пользовательских данных: {}", configFontFamily);
                } else {
                    logger.info("Нет пользовательских данных или шрифта, используется по умолчанию: {}", configFontFamily);
                }
            } catch (Exception e) {
                logger.warn("Не удалось загрузить глобальный шрифт по умолчанию из пользовательских данных, используется '{}'. Ошибка: {}", configFontFamily, e.getMessage());
            }

            String themePath = THEMES_MAP.get(configTheme);
            if (themePath != null) {
                scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource(themePath)).toExternalForm());
                logger.info("Применена тема из конфига: {}", configTheme);
            } else {
                logger.warn("Тема '{}' из конфига не найдена в карте, используется 'dark'.", configTheme);
                String fallbackPath = THEMES_MAP.get("dark");
                if (fallbackPath != null) {
                    scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource(fallbackPath)).toExternalForm());
                }
            }

            if (availableFonts.contains(configFontFamily)) {
                scene.getRoot().setStyle("-fx-font-family: \"" + configFontFamily + "\", sans-serif;");
                logger.info("Применен шрифт '{}' к сцене входа.", configFontFamily);
            } else {
                logger.info("Шрифт '{}' не загружен, используется системный шрифт по умолчанию для сцены входа.", configFontFamily);
            }

            primaryStage.setTitle("Password Manager - Login");
            primaryStage.setScene(scene);
            primaryStage.initStyle(StageStyle.UNDECORATED);
            WindowUtils.makeDraggable(primaryStage, root);
            primaryStage.centerOnScreen();
            primaryStage.show();

        } catch (IOException e) {
            logger.error("Не удалось загрузить основной FXML приложения: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Загружает пользовательские шрифты из ресурсов приложения (например, директория /fonts).
     * Поддерживаемые форматы обычно .otf и .woff2.
     *
     * @return Список успешно загруженных имен шрифтов.
     */
    private List<String> loadApplicationFonts() {
        List<String> loadedFontNames = new ArrayList<>();
        try {
            String fontsDirPath = "/fonts";
            java.net.URL fontsDirUrl = getClass().getResource(fontsDirPath);
            if (fontsDirUrl == null) {
                logger.warn("Ресурс директории шрифтов не найден: {}", fontsDirPath);
                return loadedFontNames;
            }

            java.nio.file.Path fontsDirPathNio;
            if ("jar".equals(fontsDirUrl.getProtocol())) {
                java.nio.file.FileSystem fileSystem = null;
                try {
                    fileSystem = java.nio.file.FileSystems.newFileSystem(fontsDirUrl.toURI(), Collections.emptyMap());
                    fontsDirPathNio = fileSystem.getPath(fontsDirPath);
                } catch (Exception e) {
                    logger.error("Ошибка создания файловой системы для шрифтов JAR: {}", e.getMessage(), e);
                    return loadedFontNames;
                }
            } else {
                fontsDirPathNio = java.nio.file.Paths.get(fontsDirUrl.toURI());
            }

            Set<String> supportedExtensions = Set.of(".otf", ".woff2");

            java.nio.file.Files.list(fontsDirPathNio)
                    .filter(java.nio.file.Files::isRegularFile)
                    .map(java.nio.file.Path::getFileName)
                    .map(java.nio.file.Path::toString)
                    .filter(name -> {
                        String lowerName = name.toLowerCase();
                        return supportedExtensions.stream().anyMatch(lowerName::endsWith);
                    })
                    .forEach(fontFileName -> {
                        try {
                            java.net.URL fontResourceUrl = getClass().getResource(fontsDirPath + "/" + fontFileName);
                            if (fontResourceUrl != null) {
                                Font font = Font.loadFont(getClass().getResourceAsStream(fontsDirPath + "/" + fontFileName), 10);
                                if (font != null) {
                                    logger.debug("Успешно загружен шрифт: {} (из {})", font.getName(), fontFileName);
                                    loadedFontNames.add(font.getName());
                                } else {
                                    logger.warn("Не удалось загрузить шрифт из пути: {}", fontFileName);
                                }
                            } else {
                                logger.warn("URL ресурса шрифта равен null для: {}", fontFileName);
                            }
                        } catch (Exception e) {
                            logger.error("Произошла ошибка при загрузке шрифта {}: {}", fontFileName, e.getMessage(), e);
                        }
                    });

        } catch (Exception e) {
            logger.error("Произошла ошибка при загрузке шрифтов приложения: {}", e.getMessage(), e);
        }
        return loadedFontNames;
    }

    /**
     * Запускает приложение.
     *
     * @param args Аргументы командной строки.
     */
    public static void main(String[] args) {
        launch(MainApp.class, args);
    }
}