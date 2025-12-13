package com.mrtigra.passwordmanger;

/**
 * Пользовательское исключение, выбрасываемое при попытке загрузить пользователя, но файл данных не существует.
 */
public class UserNotFoundException extends Exception {

    /**
     * Создает новое исключение с указанным подробным сообщением.
     *
     * @param message Подробное сообщение.
     */
    public UserNotFoundException(String message) {
        super(message);
    }

    /**
     * Создает новое исключение с указанным подробным сообщением и причиной.
     *
     * @param message Подробное сообщение.
     * @param cause   Причина исключения.
     */
    public UserNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}