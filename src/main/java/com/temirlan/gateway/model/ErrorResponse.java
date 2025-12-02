package com.temirlan.gateway.model;
// Импортируем классы для работы с датой и временем
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * Модель ответа с ошибкой
 * Используется для отправки информации об ошибках пользователю
 * Унифицированный формат помогает фронтенду обрабатывать ошибки
 */
@Data
// Генерирует геттеры, сеттеры и стандартные методы

@NoArgsConstructor
// Пустой конструктор

@AllArgsConstructor
// Конструктор со всеми полями

@Builder
// Паттерн Builder для удобного создания объектов
public class ErrorResponse {

    private LocalDateTime timestamp;
    // Время когда произошла ошибка
    // LocalDateTime - класс для работы с датой и временем
    // Хранит год, месяц, день, час, минуту, секунду

    private int status;
    // HTTP статус код ошибки
    // int - целое число
    // Например: 400 (Bad Request), 401 (Unauthorized), 403 (Forbidden), 500 (Internal Error)

    private String error;
    // Название типа ошибки
    // Например: "Unauthorized", "Too Many Requests"

    private String message;
    // Подробное сообщение об ошибке
    // Объясняет что пошло не так

    private String path;
    // URL путь где произошла ошибка
    // Например: /api/auth/login
    // Помогает понять на каком endpoint случилась проблема
}
