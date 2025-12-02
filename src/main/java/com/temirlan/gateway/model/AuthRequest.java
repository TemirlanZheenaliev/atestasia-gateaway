package com.temirlan.gateway.model;
// Импортируем аннотации для валидации данных
import jakarta.validation.constraints.NotBlank;
// Импортируем Lombok аннотации для автогенерации кода
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Модель запроса для аутентификации
 * Этот класс представляет данные, которые пользователь отправляет для входа
 */
@Data
// @Data - автоматически создает геттеры, сеттеры, toString, equals и hashCode методы
// Это экономит время - не нужно писать эти методы вручную

@NoArgsConstructor
// @NoArgsConstructor - создает конструктор без параметров
// Нужен для десериализации JSON в объект Java

@AllArgsConstructor
// @AllArgsConstructor - создает конструктор со всеми полями класса как параметрами
// Позволяет создавать объект так: new AuthRequest("user", "pass")

public class AuthRequest {

    @NotBlank(message = "Username is required")
    // @NotBlank - проверяет что поле не пустое и не состоит только из пробелов
    // message - сообщение об ошибке, которое вернется если валидация не прошла
    // Эта аннотация гарантирует что username всегда будет заполнен
    private String username;
    // private - поле доступно только внутри этого класса
    // String - тип данных для текста
    // username - имя переменной, где хранится логин пользователя

    @NotBlank(message = "Password is required")
    // Проверяем что пароль тоже обязательно заполнен
    private String password;
    // Переменная для хранения пароля пользователя
}
