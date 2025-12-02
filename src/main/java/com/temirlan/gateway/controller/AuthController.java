package com.temirlan.gateway.controller;

// Импорты для создания REST API
import com.temirlan.gateway.model.AuthRequest;
// Наша модель запроса на аутентификацию

import com.temirlan.gateway.model.AuthResponse;
// Наша модель ответа с токеном

import com.temirlan.gateway.util.JwtUtil;
// Утилита для работы с JWT

import jakarta.validation.Valid;
// @Valid - аннотация для валидации входящих данных

import org.springframework.beans.factory.annotation.Value;
// @Value - для чтения конфигурации

import org.springframework.http.HttpStatus;
// HTTP статус коды

import org.springframework.http.ResponseEntity;
// ResponseEntity - обертка для HTTP ответа
// Позволяет установить статус код, заголовки и тело ответа

import org.springframework.web.bind.annotation.*;
// Аннотации для REST контроллеров

/**
 * REST контроллер для аутентификации
 * Предоставляет endpoint'ы для логина и регистрации
 */
@RestController
// @RestController - помечает класс как REST контроллер
// Комбинация @Controller + @ResponseBody
// Все методы автоматически возвращают JSON (не HTML!)
// Spring автоматически конвертирует Java объекты в JSON

@RequestMapping("/auth")
// @RequestMapping - базовый путь для всех endpoint'ов в этом контроллере
// Все методы будут доступны по адресу /auth/*

public class AuthController {

    private final JwtUtil jwtUtil;
    // Утилита для создания JWT токенов

    @Value("${jwt.expiration}")
    // Читаем время жизни токена из application.yml
    private long jwtExpiration;
    // Время жизни токена в миллисекундах

    /**
     * Конструктор с внедрением зависимости
     * @param jwtUtil - утилита JWT (Spring передаст автоматически)
     */
    public AuthController(JwtUtil jwtUtil) {
        // Конструктор для Dependency Injection
        this.jwtUtil = jwtUtil;
    }

    /**
     * Endpoint для логина
     * POST /auth/login
     * @param authRequest - данные для входа (username, password)
     * @return ResponseEntity с токеном или ошибкой
     */
    @PostMapping("/login")
    // @PostMapping - обрабатывает HTTP POST запросы на /auth/login
    // POST используется для отправки данных на сервер (логин, регистрация, создание)
    // Полный путь: /auth/login
    public ResponseEntity<?> login(@Valid @RequestBody AuthRequest authRequest) {
        // ResponseEntity<?> - HTTP ответ с любым типом тела
        // <?> - generic wildcard, означает "любой тип"
        // Можем вернуть AuthResponse или ErrorResponse

        // @Valid - валидирует authRequest
        // Проверит аннотации @NotBlank в классе AuthRequest
        // Если валидация не прошла - автоматически вернет ошибку 400

        // @RequestBody - читает тело запроса и конвертирует JSON в Java объект
        // Spring автоматически десериализует JSON в AuthRequest

        // AuthRequest authRequest - параметр с данными логина

        try {
            // try-catch для обработки ошибок

            // В реальном приложении здесь должна быть проверка username/password
            // Обычно проверяют в базе данных:
            // 1. Ищем пользователя по username
            // 2. Сравниваем хеш пароля (НИКОГДА не храним пароли открытым текстом!)
            // 3. Если совпадает - генерируем токен

            // Для демо просто проверим что username и password не пустые
            if (authRequest.getUsername() == null || authRequest.getPassword() == null) {
                // == null - проверка на null (отсутствие значения)
                // || - логическое ИЛИ

                return ResponseEntity
                        // ResponseEntity - строим HTTP ответ

                        .status(HttpStatus.BAD_REQUEST)
                        // status() - устанавливаем статус код
                        // HttpStatus.BAD_REQUEST - код 400 (неверный запрос)

                        .body("Username and password are required");
                        // body() - тело ответа (что вернем клиенту)
                        // Вернем простую строку с ошибкой
            }

            // ВАЖНО: В продакшене добавить реальную проверку пользователя!
            // Пример:
            // User user = userService.findByUsername(authRequest.getUsername());
            // if (user == null || !passwordEncoder.matches(authRequest.getPassword(), user.getPassword())) {
            //     return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid credentials");
            // }

            // Генерируем JWT токен для пользователя
            String token = jwtUtil.generateToken(authRequest.getUsername());
            // generateToken() - создает JWT токен с username внутри

            // Создаем успешный ответ
            AuthResponse response = AuthResponse.builder()
                    // builder() - паттерн Builder для удобного создания объекта
                    // Помним мы добавили @Builder в класс AuthResponse

                    .token(token)
                    // Добавляем JWT токен

                    .username(authRequest.getUsername())
                    // Добавляем username

                    .message("Login successful")
                    // Сообщение об успехе

                    .expiresIn(jwtExpiration)
                    // Время жизни токена

                    .build();
                    // build() - создает финальный объект AuthResponse

            return ResponseEntity.ok(response);
            // ResponseEntity.ok() - создает ответ со статусом 200 OK
            // Spring автоматически конвертирует response в JSON
            // Клиент получит JSON вида:
            // {
            //   "token": "eyJhbGc...",
            //   "username": "user",
            //   "message": "Login successful",
            //   "expiresIn": 3600000
            // }

        } catch (Exception e) {
            // catch - ловим любые ошибки
            // Exception e - объект ошибки

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    // HttpStatus.INTERNAL_SERVER_ERROR - код 500 (внутренняя ошибка сервера)

                    .body("Authentication failed: " + e.getMessage());
                    // Возвращаем сообщение об ошибке
                    // e.getMessage() - описание ошибки
        }
    }

    /**
     * Endpoint для регистрации нового пользователя
     * POST /auth/register
     * @param authRequest - данные для регистрации
     * @return ResponseEntity с результатом
     */
    @PostMapping("/register")
    // @PostMapping - обрабатываем POST запрос на /auth/register
    public ResponseEntity<?> register(@Valid @RequestBody AuthRequest authRequest) {
        // Аналогично login - принимаем AuthRequest

        try {
            // В реальном приложении здесь должна быть логика:
            // 1. Проверить не существует ли уже такой username
            // 2. Захешировать пароль (bcrypt, argon2)
            // 3. Сохранить пользователя в базу данных
            // 4. Отправить email подтверждения (опционально)

            // Для демо просто возвращаем успех
            // Пример реальной логики:
            // if (userRepository.existsByUsername(authRequest.getUsername())) {
            //     return ResponseEntity.status(HttpStatus.CONFLICT)
            //         .body("Username already exists");
            // }
            // String hashedPassword = passwordEncoder.encode(authRequest.getPassword());
            // User user = new User(authRequest.getUsername(), hashedPassword);
            // userRepository.save(user);

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    // HttpStatus.CREATED - код 201 (ресурс создан)
                    // Стандартный код для успешного создания

                    .body("User registered successfully. Please login.");
                    // Сообщение клиенту
                    // После регистрации пользователь должен залогиниться

        } catch (Exception e) {
            // Обработка ошибок
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Registration failed: " + e.getMessage());
        }
    }

    /**
     * Endpoint для проверки токена (тестовый)
     * GET /auth/validate
     * @param authorization - заголовок Authorization
     * @return статус валидации
     */
    @GetMapping("/validate")
    // @GetMapping - обрабатывает GET запросы
    // GET используется для получения данных (не изменяет состояние)
    public ResponseEntity<?> validateToken(
            @RequestHeader(value = "Authorization", required = false) String authorization
            // @RequestHeader - читает значение из заголовка HTTP
            // value = "Authorization" - имя заголовка
            // required = false - заголовок необязательный (может отсутствовать)
            // String authorization - переменная с значением заголовка
    ) {

        if (authorization == null || !authorization.startsWith("Bearer ")) {
            // Проверяем формат заголовка
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body("Invalid authorization header");
        }

        try {
            String token = authorization.substring(7);
            // Извлекаем токен (убираем "Bearer ")

            String username = jwtUtil.extractUsername(token);
            // Получаем username из токена

            boolean isValid = jwtUtil.validateToken(token, username);
            // Проверяем валидность токена

            if (isValid) {
                // Токен действителен
                return ResponseEntity.ok("Token is valid for user: " + username);
                // Возвращаем 200 OK
            } else {
                // Токен недействителен
                return ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .body("Token is invalid or expired");
            }

        } catch (Exception e) {
            // Ошибка при проверке токена
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Token validation failed: " + e.getMessage());
        }
    }
}
