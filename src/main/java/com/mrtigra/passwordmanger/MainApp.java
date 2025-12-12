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
 * The main application class for the Password Manager.
 * Initializes the application, loads fonts, applies the global theme and font,
 * and starts the login screen.
 */
public class MainApp extends Application {

    private static final Logger logger = LogManager.getLogger(MainApp.class);

    /**
     * A list of font names loaded from the application resources.
     */
    public static List<String> availableFonts = new ArrayList<>();

    private static final Map<String, String> THEMES_MAP = Map.of(
            "light", "/css/light-theme.css",
            "dark", "/css/dark-theme.css"
    );

    /**
     * Starts the JavaFX application.
     * Loads the login FXML, applies the global theme and font, and displays the login window.
     *
     * @param primaryStage The primary stage for this application.
     * @throws Exception If an error occurs during application startup.
     */
    @Override
    public void start(Stage primaryStage) throws Exception {
        try {
            List<String> loadedFonts = loadApplicationFonts();
            MainApp.availableFonts = loadedFonts;
            logger.info("Available application fonts loaded: {}", loadedFonts);

            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Parent root = fxmlLoader.load();
            Rectangle2D screenBounds = Screen.getPrimary().getVisualBounds();
            double windowWidth = screenBounds.getWidth() * 0.65;
            double windowHeight = screenBounds.getHeight() * 0.65;
            Scene scene = new Scene(root, windowWidth, windowHeight);

            // --- LOAD GLOBAL THEME AND FONT FROM CONFIG/USER DATA ---
            String configTheme = "dark"; // Fallback
            String configFontFamily = "HandSansUI"; // Default font

            try {
                configTheme = StorageService.loadGlobalDefaultTheme(); // Call the new method
                logger.info("Loaded global default theme from config: {}", configTheme);
            } catch (Exception e) {
                logger.warn("Could not load global default theme, using 'dark'. Error: {}", e.getMessage());
            }

            // --- ATTEMPT TO LOAD GLOBAL FONT FROM USER DATA (if file exists) ---
            try {
                User tempUser = UserStorageService.loadUser(); // Use UserStorageService
                if (tempUser != null && tempUser.getFontFamily() != null) {
                    configFontFamily = tempUser.getFontFamily();
                    logger.info("Loaded global default font from user data: {}", configFontFamily);
                } else {
                    logger.info("No user data or font found, using default: {}", configFontFamily);
                }
            } catch (Exception e) {
                logger.warn("Could not load global default font from user data, using '{}'. Error: {}", configFontFamily, e.getMessage());
            }

            String themePath = THEMES_MAP.get(configTheme);
            if (themePath != null) {
                scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource(themePath)).toExternalForm());
                logger.info("Applied theme from config: {}", configTheme);
            } else {
                logger.warn("Theme '{}' from config not found in map, using 'dark'.", configTheme);
                String fallbackPath = THEMES_MAP.get("dark");
                if (fallbackPath != null) {
                    scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource(fallbackPath)).toExternalForm());
                }
            }

            // --- APPLY FONT TO THE SCENE ---
            // Check if the font is available in availableFonts
            if (availableFonts.contains(configFontFamily)) {
                scene.getRoot().setStyle("-fx-font-family: \"" + configFontFamily + "\", sans-serif;");
                logger.info("Applied font '{}' to login scene.", configFontFamily);
            } else {
                // If the font is not found, use the system or default JavaFX font
                logger.info("Font '{}' not loaded, using default system font for login scene.", configFontFamily);
            }
            // --- END APPLYING FONT ---

            primaryStage.setTitle("Password Manager - Login");
            primaryStage.setScene(scene);
            primaryStage.initStyle(StageStyle.UNDECORATED);
            WindowUtils.makeDraggable(primaryStage, root);
            primaryStage.centerOnScreen();
            primaryStage.show();

        } catch (IOException e) {
            logger.error("Failed to load main application FXML: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Loads custom fonts from the application resources (e.g., /fonts directory).
     * Supported formats are typically .otf and .woff2.
     *
     * @return A list of successfully loaded font names.
     */
    private List<String> loadApplicationFonts() {
        List<String> loadedFontNames = new ArrayList<>();
        try {
            String fontsDirPath = "/fonts";
            java.net.URL fontsDirUrl = getClass().getResource(fontsDirPath);
            if (fontsDirUrl == null) {
                logger.warn("Fonts directory resource not found: {}", fontsDirPath);
                return loadedFontNames;
            }

            java.nio.file.Path fontsDirPathNio;
            if ("jar".equals(fontsDirUrl.getProtocol())) {
                java.nio.file.FileSystem fileSystem = null;
                try {
                    fileSystem = java.nio.file.FileSystems.newFileSystem(fontsDirUrl.toURI(), Collections.emptyMap());
                    fontsDirPathNio = fileSystem.getPath(fontsDirPath);
                } catch (Exception e) {
                    logger.error("Error creating filesystem for JAR fonts: {}", e.getMessage(), e);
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
                                    logger.debug("Successfully loaded font: {} (from {})", font.getName(), fontFileName);
                                    loadedFontNames.add(font.getName());
                                } else {
                                    logger.warn("Could not load font from path: {}", fontFileName);
                                }
                            } else {
                                logger.warn("Font resource URL is null for: {}", fontFileName);
                            }
                        } catch (Exception e) {
                            logger.error("An error occurred while loading font {}: {}", fontFileName, e.getMessage(), e);
                        }
                    });

        } catch (Exception e) {
            logger.error("An error occurred while loading application fonts: {}", e.getMessage(), e);
        }
        return loadedFontNames;
    }

    /**
     * Launches the application.
     *
     * @param args The command line arguments.
     */
    public static void main(String[] args) {
        launch(MainApp.class, args);
    }
}