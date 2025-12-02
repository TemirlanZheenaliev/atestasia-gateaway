package com.temirlan.gateway.exception;

// Импорты для обработки ошибок
import com.temirlan.gateway.model.ErrorResponse;
// Наша модель для ответа с ошибкой

import org.springframework.http.HttpStatus;
// HTTP статус коды

import org.springframework.http.ResponseEntity;
// Для формирования HTTP ответа

import org.springframework.web.bind.annotation.ExceptionHandler;
// @ExceptionHandler - обрабатывает конкретный тип исключения

import org.springframework.web.bind.annotation.RestControllerAdvice;
// @RestControllerAdvice - глобальный обработчик ошибок для REST контроллеров
// Перехватывает исключения из ВСЕХ контроллеров приложения

import org.springframework.web.bind.support.WebExchangeBindException;
// WebExchangeBindException - ошибка валидации данных в WebFlux
// Выбрасывается когда @Valid находит ошибки

import java.time.LocalDateTime;
// Для хранения времени ошибки

/**
 * Глобальный обработчик исключений
 * Перехватывает ошибки из всех контроллеров
 * Преобразует исключения в понятный JSON формат
 */
@RestControllerAdvice
// @RestControllerAdvice - помечает класс как глобальный обработчик ошибок
// Комбинация @ControllerAdvice + @ResponseBody
// Автоматически применяется ко всем @RestController в приложении
// Перехватывает исключения ДО того как они вернутся пользователю

public class GlobalExceptionHandler {

    /**
     * Обрабатывает ошибки валидации данных
     * Срабатывает когда @Valid находит проблемы с входными данными
     * @param ex - исключение валидации
     * @return ResponseEntity с детальным описанием ошибок
     */
    @ExceptionHandler(WebExchangeBindException.class)
    // @ExceptionHandler - говорит "обрабатывай этот тип исключения"
    // WebExchangeBindException.class - класс исключения для валидации в WebFlux
    // Когда в контроллере @Valid находит ошибку - попадаем сюда
    // Например: пустой username или password в AuthRequest

    public ResponseEntity<ErrorResponse> handleValidationException(
            // ResponseEntity<ErrorResponse> - возвращаем HTTP ответ с нашей моделью ошибки
            WebExchangeBindException ex
            // WebExchangeBindException ex - объект исключения с деталями
    ) {

        StringBuilder message = new StringBuilder("Validation failed: ");
        // StringBuilder - класс для эффективного построения строк
        // String неизменяемый, StringBuilder позволяет добавлять части
        // new StringBuilder() - создаем пустой строитель
        // "Validation failed: " - начальный текст
        // message - будем собирать все ошибки валидации в одну строку

        ex.getBindingResult().getFieldErrors().forEach(error ->
                // ex.getBindingResult() - получаем результат валидации
                // getFieldErrors() - получаем список ошибок полей
                // Возвращает List<FieldError> - список проблемных полей
                // forEach() - перебираем каждую ошибку
                // error -> - лямбда, error это одна ошибка поля

                message.append(error.getField())
                        // append() - добавляет текст к StringBuilder
                        // error.getField() - имя поля с ошибкой (например "username")

                        .append(": ")
                        // Добавляем двоеточие с пробелом для читаемости

                        .append(error.getDefaultMessage())
                        // error.getDefaultMessage() - сообщение об ошибке
                        // Например "Username is required" из @NotBlank

                        .append("; ")
                        // Добавляем точку с запятой между ошибками
        );
        // Результат например: "Validation failed: username: Username is required; password: Password is required; "

        ErrorResponse errorResponse = ErrorResponse.builder()
                // ErrorResponse.builder() - создаем ответ об ошибке через паттерн Builder
                // Помним мы добавили @Builder в класс ErrorResponse

                .timestamp(LocalDateTime.now())
                // LocalDateTime.now() - текущая дата и время
                // Показываем когда произошла ошибка

                .status(HttpStatus.BAD_REQUEST.value())
                // HttpStatus.BAD_REQUEST - код 400 (неверный запрос)
                // .value() - получаем числовое значение (400)
                // int status хранит число, не enum

                .error("Bad Request")
                // Название типа ошибки

                .message(message.toString())
                // message.toString() - конвертируем StringBuilder в обычный String
                // Это наше собранное сообщение со всеми ошибками

                .path(ex.getMethodParameter().getMethod().getName())
                // getMethodParameter() - параметр метода где произошла ошибка
                // getMethod() - метод контроллера (например login)
                // getName() - имя метода
                // path - показываем в каком методе ошибка

                .build();
                // build() - создаем финальный объект ErrorResponse

        return ResponseEntity
                // ResponseEntity - строим HTTP ответ

                .status(HttpStatus.BAD_REQUEST)
                // Статус 400 Bad Request

                .body(errorResponse);
                // body() - тело ответа (наш ErrorResponse)
                // Spring автоматически конвертирует в JSON
    }

    /**
     * Обрабатывает все остальные непредвиденные ошибки
     * Catch-all обработчик для любых других исключений
     * @param ex - любое исключение
     * @return ResponseEntity с общим сообщением об ошибке
     */
    @ExceptionHandler(Exception.class)
    // Exception.class - базовый класс всех исключений
    // Этот метод поймает ВСЕ исключения которые не обработаны другими @ExceptionHandler
    // Работает как "запасной аэродром"

    public ResponseEntity<ErrorResponse> handleGeneralException(Exception ex) {
        // Exception ex - любое исключение

        ErrorResponse errorResponse = ErrorResponse.builder()
                // Создаем ErrorResponse

                .timestamp(LocalDateTime.now())
                // Текущее время

                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                // HttpStatus.INTERNAL_SERVER_ERROR - код 500
                // Внутренняя ошибка сервера
                // value() - получаем число 500

                .error("Internal Server Error")
                // Название ошибки

                .message(ex.getMessage())
                // ex.getMessage() - сообщение из исключения
                // Может быть null, лучше проверять в продакшене!

                .path("N/A")
                // "N/A" - Not Available
                // Для общих ошибок путь неизвестен

                .build();

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                // Возвращаем 500 статус

                .body(errorResponse);
                // Тело с описанием ошибки
    }

    /**
     * Обрабатывает ошибки авторизации (если настроить)
     * Можно добавить свой тип исключения для авторизации
     */
    // Пример дополнительного обработчика:
    // @ExceptionHandler(UnauthorizedException.class)
    // public ResponseEntity<ErrorResponse> handleUnauthorizedException(UnauthorizedException ex) {
    //     ErrorResponse errorResponse = ErrorResponse.builder()
    //         .timestamp(LocalDateTime.now())
    //         .status(HttpStatus.UNAUTHORIZED.value())
    //         .error("Unauthorized")
    //         .message(ex.getMessage())
    //         .path(ex.getPath())
    //         .build();
    //     return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
    // }
}

/*
 * Пояснение: Как это работает?
 *
 * 1. Пользователь отправляет запрос с ошибкой
 *    Например POST /auth/login с пустым username
 *
 * 2. @Valid в контроллере проверяет данные
 *    Находит что username пустой (нарушает @NotBlank)
 *
 * 3. Spring выбрасывает WebExchangeBindException
 *
 * 4. @RestControllerAdvice перехватывает исключение
 *
 * 5. Находит метод с @ExceptionHandler(WebExchangeBindException.class)
 *
 * 6. Метод создает ErrorResponse с деталями
 *
 * 7. Spring конвертирует ErrorResponse в JSON
 *
 * 8. Пользователь получает понятный ответ:
 *    {
 *      "timestamp": "2025-01-26T10:30:00",
 *      "status": 400,
 *      "error": "Bad Request",
 *      "message": "Validation failed: username: Username is required; ",
 *      "path": "login"
 *    }
 *
 * Без этого класса пользователь получил бы некрасивый stack trace!
 */
