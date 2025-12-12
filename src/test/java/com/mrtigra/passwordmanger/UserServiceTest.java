// src/test/java/com/mrtigra/passwordmanger/UserServiceTest.java
package com.mrtigra.passwordmanger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import static org.junit.jupiter.api.Assertions.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

class UserServiceTest {

    private UserService userService;
    private Path tempUserFile;

    @BeforeEach
    void setUp() throws IOException {
        // Создаём временный файл для тестов
        tempUserFile = Paths.get("temp_user_data_test.json");
        // Удаляем старый файл, если он остался от прошлого теста
        Files.deleteIfExists(tempUserFile);
        userService = new UserService(); // UserService теперь использует UserStorageService
    }



    @Test
    @DisplayName("Тест аутентификации с неверным паролем")
    void testAuthenticateWrongPassword() throws Exception {
        String login = "wrongpassuser";
        String correctPassword = "CorrectPass789@";
        String wrongPassword = "WrongPass000";

        userService.registerUser(login, correctPassword);

        User authenticatedUser = assertDoesNotThrow(() -> userService.authenticateUser(login, wrongPassword), "Аутентификация с неверным паролем не должна вызвать исключение");
        assertNull(authenticatedUser, "Аутентифицированный пользователь должен быть null при неверном пароле");
    }


    @Nested
    @DisplayName("Тест смены пароля")
    class ChangePasswordTests {

        String login = "changepassuser";
        String initialPassword = "InitialPass1!";
        String newPassword = "NewPass2@";
        String oldPassword = "OldPass3#";
        User currentUser;

        @BeforeEach
        void setUpUser() throws Exception {
            currentUser = userService.registerUser(login, initialPassword);
        }

        @Test
        @DisplayName("Тест успешной смены пароля")
        void testChangePasswordSuccessfully() throws Exception {
            boolean success = assertDoesNotThrow(() -> userService.changeUserPassword(currentUser, initialPassword, newPassword), "Смена пароля не должна вызвать исключение");
            assertTrue(success, "Метод changeUserPassword должен вернуть true при успехе");

            // Попробуем залогиниться с новым паролем
            User authenticatedWithNewPass = userService.authenticateUser(login, newPassword);
            assertNotNull(authenticatedWithNewPass, "Пользователь должен аутентифицироваться с новым паролем");

            // Попробуем залогиниться со старым паролем - должно не получиться
            User authenticatedWithOldPass = userService.authenticateUser(login, initialPassword);
            assertNull(authenticatedWithOldPass, "Пользователь НЕ должен аутентифицироваться со старым паролем");
        }

        @Test
        @DisplayName("Тест смены пароля с неверным старым паролем")
        void testChangePasswordWithWrongOldPassword() throws Exception {
            boolean success = assertDoesNotThrow(() -> userService.changeUserPassword(currentUser, oldPassword, newPassword), "Смена пароля с неверным старым паролем не должна вызвать исключение");
            assertFalse(success, "Метод changeUserPassword должен вернуть false при неверном старом пароле");

            // Попробуем залогиниться с новым паролем - не должно получиться
            User authenticatedWithNewPass = userService.authenticateUser(login, newPassword);
            assertNull(authenticatedWithNewPass, "Пользователь НЕ должен аутентифицироваться с новым паролем, если старый был неверен");

            // Попробуем залогиниться с изначальным паролем - должно получиться
            User authenticatedWithInitialPass = userService.authenticateUser(login, initialPassword);
            assertNotNull(authenticatedWithInitialPass, "Пользователь должен аутентифицироваться с изначальным паролем");
        }
    }

    // Убедимся, что временный файл удаляется после каждого теста
    // Это можно сделать через @AfterEach, но в простых случаях можно положиться на GC и ручную очистку.
    // Лучше всего использовать @TempDir от JUnit Jupiter, но для простоты используем ручную очистку в setUp.
}