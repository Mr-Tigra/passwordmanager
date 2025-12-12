// src/main/java/com/mrtigra/passwordmanger/WindowUtils.java
package com.mrtigra.passwordmanger;

import javafx.event.EventHandler;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;

/**
 * Utility class for common window operations in the Password Manager application.
 * Provides methods for showing styled alerts and confirmation dialogs,
 * making windows draggable, and handling window state changes (minimize, maximize, close).
 */
public class WindowUtils {
    // Removed: private static final String CSS_PATH = ...
    // CSS_PATH is no longer used as themes are applied individually via themePath parameter
    // private static final String CSS_PATH = WindowUtils.class.getResource("/css/style.css").toExternalForm();

    /**
     * Shows an alert dialog with specified title, header, content, and type.
     * Applies the given theme stylesheet and font family to the dialog.
     *
     * @param title      The title of the alert dialog.
     * @param header     The header text of the alert dialog.
     * @param content    The main content text of the alert dialog.
     * @param type       The type of the alert (e.g., INFORMATION, WARNING, ERROR, CONFIRMATION).
     * @param themePath  The path to the CSS theme file to apply, or null for default.
     * @param fontFamily The font family to apply to the dialog, or null for default.
     */
    public static void showAlert(String title, String header, String content, Alert.AlertType type, String themePath, String fontFamily) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);

        // Apply theme
        if (themePath != null) {
            java.net.URL resourceURL = WindowUtils.class.getResource(themePath);
            if (resourceURL != null) {
                alert.getDialogPane().getStylesheets().add(resourceURL.toExternalForm());
            }
        }

        // Apply font
        if (fontFamily != null) {
            alert.getDialogPane().setStyle("-fx-font-family: \"" + fontFamily + "\", \"Inter\", sans-serif;");
        }

        alert.showAndWait();
    }

    /**
     * Shows an information alert dialog with specified title, header, and content.
     * Applies the given theme stylesheet and font family to the dialog.
     * This is a convenience method that defaults the alert type to INFORMATION.
     *
     * @param title      The title of the alert dialog.
     * @param header     The header text of the alert dialog.
     * @param content    The main content text of the alert dialog.
     * @param themePath  The path to the CSS theme file to apply, or null for default.
     * @param fontFamily The font family to apply to the dialog, or null for default.
     */
    public static void showAlert(String title, String header, String content, String themePath, String fontFamily) {
        showAlert(title, header, content, Alert.AlertType.INFORMATION, themePath, fontFamily);
    }

    /**
     * Shows a confirmation dialog with specified title, header, and content.
     * Applies the given theme stylesheet and font family to the dialog.
     *
     * @param title      The title of the confirmation dialog.
     * @param header     The header text of the confirmation dialog.
     * @param content    The main content text of the confirmation dialog.
     * @param themePath  The path to the CSS theme file to apply, or null for default.
     * @param fontFamily The font family to apply to the dialog, or null for default.
     * @return true if the user clicked OK, false otherwise.
     */
    public static boolean showConfirmation(String title, String header, String content, String themePath, String fontFamily) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);

        // Apply theme
        if (themePath != null) {
            java.net.URL resourceURL = WindowUtils.class.getResource(themePath);
            if (resourceURL != null) {
                alert.getDialogPane().getStylesheets().add(resourceURL.toExternalForm());
            }
        }

        // Apply font
        if (fontFamily != null) {
            alert.getDialogPane().setStyle("-fx-font-family: \"" + fontFamily + "\", \"Inter\", sans-serif;");
        }

        Optional<ButtonType> result = alert.showAndWait();
        return result.orElse(ButtonType.CANCEL) == ButtonType.OK;
    }


    // --- Existing window utility methods ---
    private static double _dragOffsetX = 0;
    private static double _dragOffsetY = 0;

    /**
     * Makes the given stage draggable using the specified parent node as the drag handle.
     * The stage's position is updated based on mouse movement events on the parent node.
     *
     * @param stage The stage to make draggable.
     * @param root  The parent node that acts as the drag handle.
     */
    public static void makeDraggable(Stage stage, Parent root) {
        root.setOnMousePressed(new EventHandler<MouseEvent>() {
            @Override
            public void handle(MouseEvent event) {
                if (event.getButton() == javafx.scene.input.MouseButton.PRIMARY) {
                    stage.setOpacity(0.95);
                    _dragOffsetX = event.getScreenX() - stage.getX();
                    _dragOffsetY = event.getScreenY() - stage.getY();
                }
            }
        });
        root.setOnMouseDragged(new EventHandler<MouseEvent>() {
            @Override
            public void handle(MouseEvent event) {
                if (event.getButton() == javafx.scene.input.MouseButton.PRIMARY) {
                    stage.setX(event.getScreenX() - _dragOffsetX);
                    stage.setY(event.getScreenY() - _dragOffsetY);
                }
            }
        });
        root.setOnMouseReleased(new EventHandler<MouseEvent>() {
            @Override
            public void handle(MouseEvent event) {
                if (event.getButton() == javafx.scene.input.MouseButton.PRIMARY) {
                    stage.setOpacity(1.0);
                }
            }
        });
    }

    /**
     * Minimizes the given stage.
     *
     * @param stage The stage to minimize.
     */
    public static void minimize(Stage stage) {
        if (stage != null) {
            stage.setIconified(true);
        }
    }

    /**
     * Toggles the maximized state of the given stage.
     *
     * @param stage The stage to toggle maximization for.
     */
    public static void toggleMaximize(Stage stage) {
        if (stage != null) {
            stage.setMaximized(!stage.isMaximized());
        }
    }

    /**
     * Closes the given stage.
     * Optionally, a confirmation dialog could be added here based on user settings or context.
     *
     * @param stage       The stage to close.
     * @param currentUser The current user (can be used for confirmation logic if needed).
     */
    public static void close(Stage stage, User currentUser) {
        // Example: Confirmation logic could be added here if required
        // String theme = (currentUser != null) ? currentUser.getTheme() : "dark";
        // String fontFamily = (currentUser != null) ? currentUser.getFontFamily() : null;
        // String themePath = MainController.THEMES_MAP.get(theme);
        // if (!showConfirmation("Confirm Close", "Close Application?", "Are you sure?", themePath, fontFamily)) {
        //     return;
        // }
        if (stage != null) {
            stage.close();
        }
    }
}