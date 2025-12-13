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
 * Вспомогательный класс для общих операций с окнами в приложении Password Manager.
 * Предоставляет методы для отображения стилизованных оповещений и диалогов подтверждения,
 * делает окна перетаскиваемыми и обрабатывает изменения состояния окна (свернуть, развернуть, закрыть).
 */
public class WindowUtils {

    /**
     * Показывает диалог оповещения с указанным заголовком, заголовком, содержимым и типом.
     * Применяет заданный стиль темы и семейство шрифтов к диалогу.
     *
     * @param title      Заголовок диалога оповещения.
     * @param header     Текст заголовка диалога оповещения.
     * @param content    Основной текст содержимого диалога оповещения.
     * @param type       Тип оповещения (например, INFORMATION, WARNING, ERROR, CONFIRMATION).
     * @param themePath  Путь к файлу темы CSS для применения или null для значения по умолчанию.
     * @param fontFamily Семейство шрифтов для применения к диалогу или null для значения по умолчанию.
     */
    public static void showAlert(String title, String header, String content, Alert.AlertType type, String themePath, String fontFamily) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);

        if (themePath != null) {
            java.net.URL resourceURL = WindowUtils.class.getResource(themePath);
            if (resourceURL != null) {
                alert.getDialogPane().getStylesheets().add(resourceURL.toExternalForm());
            }
        }

        if (fontFamily != null) {
            alert.getDialogPane().setStyle("-fx-font-family: \"" + fontFamily + "\", \"Inter\", sans-serif;");
        }

        alert.showAndWait();
    }

    /**
     * Показывает диалог информационного оповещения с указанным заголовком, заголовком и содержимым.
     * Применяет заданный стиль темы и семейство шрифтов к диалогу.
     * Это удобный метод, который по умолчанию устанавливает тип оповещения как INFORMATION.
     *
     * @param title      Заголовок диалога оповещения.
     * @param header     Текст заголовка диалога оповещения.
     * @param content    Основной текст содержимого диалога оповещения.
     * @param themePath  Путь к файлу темы CSS для применения или null для значения по умолчанию.
     * @param fontFamily Семейство шрифтов для применения к диалогу или null для значения по умолчанию.
     */
    public static void showAlert(String title, String header, String content, String themePath, String fontFamily) {
        showAlert(title, header, content, Alert.AlertType.INFORMATION, themePath, fontFamily);
    }

    /**
     * Показывает диалог подтверждения с указанным заголовком, заголовком и содержимым.
     * Применяет заданный стиль темы и семейство шрифтов к диалогу.
     *
     * @param title      Заголовок диалога подтверждения.
     * @param header     Текст заголовка диалога подтверждения.
     * @param content    Основной текст содержимого диалога подтверждения.
     * @param themePath  Путь к файлу темы CSS для применения или null для значения по умолчанию.
     * @param fontFamily Семейство шрифтов для применения к диалогу или null для значения по умолчанию.
     * @return true, если пользователь нажал OK, иначе false.
     */
    public static boolean showConfirmation(String title, String header, String content, String themePath, String fontFamily) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);

        if (themePath != null) {
            java.net.URL resourceURL = WindowUtils.class.getResource(themePath);
            if (resourceURL != null) {
                alert.getDialogPane().getStylesheets().add(resourceURL.toExternalForm());
            }
        }

        if (fontFamily != null) {
            alert.getDialogPane().setStyle("-fx-font-family: \"" + fontFamily + "\", \"Inter\", sans-serif;");
        }

        Optional<ButtonType> result = alert.showAndWait();
        return result.orElse(ButtonType.CANCEL) == ButtonType.OK;
    }


    private static double _dragOffsetX = 0;
    private static double _dragOffsetY = 0;

    /**
     * Делает заданную сцену перетаскиваемой, используя указанный родительский узел в качестве ручки перетаскивания.
     * Положение сцены обновляется на основе событий движения мыши на родительском узле.
     *
     * @param stage Сцена для перетаскивания.
     * @param root  Родительский узел, который действует как ручка перетаскивания.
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
     * Сворачивает заданную сцену.
     *
     * @param stage Сцена для сворачивания.
     */
    public static void minimize(Stage stage) {
        if (stage != null) {
            stage.setIconified(true);
        }
    }

    /**
     * Переключает состояние развернутости заданной сцены.
     *
     * @param stage Сцена для переключения развертывания.
     */
    public static void toggleMaximize(Stage stage) {
        if (stage != null) {
            stage.setMaximized(!stage.isMaximized());
        }
    }

    /**
     * Закрывает заданную сцену.
     * При необходимости, диалог подтверждения может быть добавлен здесь на основе пользовательских настроек или контекста.
     *
     * @param stage       Сцена для закрытия.
     * @param currentUser Текущий пользователь (может использоваться для логики подтверждения, если необходимо).
     */
    public static void close(Stage stage, User currentUser) {
        if (stage != null) {
            stage.close();
        }
    }
}