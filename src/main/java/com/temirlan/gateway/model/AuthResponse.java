package com.temirlan.gateway.model;
// Импортируем Lombok для упрощения кода
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Модель ответа после успешной аутентификации
 * Этот класс содержит JWT токен, который отправляется пользователю
 */
@Data
// @Data - генерирует геттеры/сеттеры и другие стандартные методы

@NoArgsConstructor
// Конструктор без параметров

@AllArgsConstructor
// Конструктор со всеми параметрами

@Builder
// @Builder - позволяет создавать объект через паттерн Builder
// Пример: AuthResponse.builder().token("abc123").username("user").build()
// Это удобнее чем конструктор когда много полей
public class AuthResponse {

    private String token;
    // JWT токен, который будет использоваться для аутентификации запросов
    // Пользователь должен включать этот токен в заголовок Authorization

    private String username;
    // Имя пользователя, которое вернется в ответе
    // Полезно для фронтенда чтобы показать кто залогинился

    private String message;
    // Дополнительное сообщение (например "Login successful")
    // Помогает пользователю понять что произошло

    private long expiresIn;
    // Время жизни токена в миллисекундах
    // Показывает через сколько токен станет недействительным
    // long - тип для больших целых чисел (может хранить очень большие числа)
}
