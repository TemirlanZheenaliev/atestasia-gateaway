package com.temirlan.gateway.filter;

// Импорты для работы с фильтрами
import com.temirlan.gateway.util.JwtUtil;
// JwtUtil - наш класс для работы с JWT токенами

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
// Цепочка фильтров Gateway

import org.springframework.cloud.gateway.filter.GlobalFilter;
// Интерфейс глобального фильтра

import org.springframework.core.Ordered;
// Для определения порядка фильтров

import org.springframework.http.HttpHeaders;
// HttpHeaders - класс для работы с HTTP заголовками
// Заголовки - это метаданные запроса (Content-Type, Authorization и т.д.)

import org.springframework.http.HttpStatus;
// HTTP статус коды

import org.springframework.http.server.reactive.ServerHttpRequest;
// ServerHttpRequest - реактивный HTTP запрос

import org.springframework.stereotype.Component;
// Аннотация для Spring компонента

import org.springframework.web.server.ServerWebExchange;
// Контекст запроса/ответа

import reactor.core.publisher.Mono;
// Реактивный тип Mono

import java.util.List;
// List - интерфейс для списков (коллекций)

/**
 * Фильтр для проверки JWT токенов
 * Извлекает токен из заголовка Authorization и валидирует его
 * Блокирует запросы с невалидным или отсутствующим токеном
 */
@Component
// Spring управляет этим классом
public class
JwtAuthenticationFilter implements GlobalFilter, Ordered {
    // Реализуем два интерфейса

    private final JwtUtil jwtUtil;
    // final - внедряется через конструктор один раз
    // jwtUtil - наш помощник для работы с JWT

    // Список путей которые доступны без аутентификации
    private static final List<String> OPEN_ENDPOINTS = List.of(
            // List.of() - создает неизменяемый список (immutable list)
            // static final - константа класса

            "/auth/login",
            // Путь для логина - не требует токена (очевидно!)

            "/auth/register",
            // Путь для регистрации - тоже не требует токена

            "/actuator"
            // Actuator endpoints для мониторинга
            // В продакшене лучше тоже защитить!
    );

    /**
     * Конструктор с внедрением зависимости
     * @param jwtUtil - утилита для JWT (Spring передаст автоматически)
     */
    public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        // Конструктор принимает JwtUtil
        // Spring находит Bean типа JwtUtil и передает сюда

        this.jwtUtil = jwtUtil;
        // Сохраняем в поле класса
    }

    /**
     * Главный метод фильтра
     * @param exchange - контекст запроса
     * @param chain - цепочка следующих фильтров
     * @return Mono<Void> - асинхронный результат
     */
    @Override
    // Переопределяем метод из GlobalFilter
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        ServerHttpRequest request = exchange.getRequest();
        // Получаем объект запроса
        // ServerHttpRequest - содержит URL, заголовки, метод (GET/POST) и т.д.

        String path = request.getURI().getPath();
        // getURI() - получаем URI запроса
        // getPath() - извлекаем путь (например "/api/users")
        // String path - путь куда идет запрос

        // Проверяем является ли путь открытым (не требует аутентификации)
        if (isOpenEndpoint(path)) {
            // isOpenEndpoint() - наш метод ниже

            return chain.filter(exchange);
            // Если путь открытый - сразу пропускаем дальше
            // Не проверяем токен
        }

        // Извлекаем заголовок Authorization
        List<String> authHeaders = request.getHeaders().get(HttpHeaders.AUTHORIZATION);
        // request.getHeaders() - получаем все заголовки запроса
        // get(HttpHeaders.AUTHORIZATION) - ищем заголовок "Authorization"
        // Возвращает List<String> потому что заголовок может быть несколько раз
        // HttpHeaders.AUTHORIZATION - константа со значением "Authorization"

        if (authHeaders == null || authHeaders.isEmpty()) {
            // authHeaders == null - заголовок вообще не передан
            // || - логическое ИЛИ (хотя бы одно условие true)
            // authHeaders.isEmpty() - список пустой

            return onError(exchange, "Missing authorization header", HttpStatus.UNAUTHORIZED);
            // Возвращаем ошибку 401 Unauthorized
            // onError() - наш метод ниже для отправки ошибки
        }

        String authHeader = authHeaders.get(0);
        // get(0) - берем первый элемент из списка
        // authHeader - значение заголовка Authorization
        // Обычно выглядит как: "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."

        if (!authHeader.startsWith("Bearer ")) {
            // startsWith() - проверяет начинается ли строка с указанного текста
            // ! - отрицание (НЕ)
            // "Bearer " - стандартный префикс для JWT токенов (с пробелом в конце!)

            return onError(exchange, "Invalid authorization header format", HttpStatus.UNAUTHORIZED);
            // Если заголовок не начинается с "Bearer " - это ошибка формата
        }

        String token = authHeader.substring(7);
        // substring(7) - берем подстроку начиная с 7-го символа
        // "Bearer " это 7 символов (включая пробел)
        // Вырезаем токен без префикса "Bearer "

        try {
            // try - блок для обработки возможных ошибок
            // Если внутри произойдет исключение - перейдем в catch

            String username = jwtUtil.extractUsername(token);
            // Извлекаем username из токена
            // Если токен невалидный - выбросится исключение

            if (!jwtUtil.validateToken(token, username)) {
                // validateToken() - проверяет не истек ли токен и совпадает ли username
                // ! - отрицание, проверяем что токен НЕвалидный

                return onError(exchange, "Invalid or expired token", HttpStatus.UNAUTHORIZED);
                // Токен недействителен или просрочен
            }

            // Добавляем username в заголовки для последующих фильтров
            ServerHttpRequest modifiedRequest = exchange.getRequest().mutate()
                    // mutate() - создает изменяемую копию запроса
                    // Оригинальный request immutable (неизменяемый)

                    .header("X-Username", username)
                    // Добавляем новый заголовок "X-Username" со значением username
                    // X- префикс означает пользовательский (custom) заголовок
                    // Следующие сервисы смогут прочитать username без парсинга JWT

                    .build();
                    // build() - создает финальный объект запроса

            return chain.filter(exchange.mutate().request(modifiedRequest).build());
            // exchange.mutate() - создаем изменяемую копию exchange
            // request(modifiedRequest) - заменяем запрос на модифицированный
            // build() - создаем новый exchange
            // chain.filter() - передаем дальше по цепочке с измененным запросом

        } catch (Exception e) {
            // catch - ловим любое исключение
            // Exception e - переменная с информацией об ошибке
            // Сюда попадаем если JWT невалидный, просрочен или поврежден

            return onError(exchange, "JWT validation failed: " + e.getMessage(), HttpStatus.UNAUTHORIZED);
            // Возвращаем ошибку с описанием что пошло не так
            // e.getMessage() - сообщение об ошибке
        }
    }

    /**
     * Проверяет является ли путь открытым (не требует аутентификации)
     * @param path - путь запроса
     * @return true если путь открытый, false если требует аутентификации
     */
    private boolean isOpenEndpoint(String path) {
        // boolean - примитивный тип true/false
        // private - метод используется только внутри класса

        return OPEN_ENDPOINTS.stream()
                // stream() - создает поток для обработки коллекции
                // Stream API - функциональный стиль работы с коллекциями

                .anyMatch(path::startsWith);
                // anyMatch() - проверяет есть ли хотя бы один элемент удовлетворяющий условию
                // path::startsWith - method reference
                // Проверяет начинается ли path с какого-то из открытых путей
                // Например если path = "/auth/login/test" и открытый путь "/auth/login"
                // то startsWith вернет true
    }

    /**
     * Отправляет ошибку клиенту
     * @param exchange - контекст запроса/ответа
     * @param message - сообщение об ошибке
     * @param httpStatus - HTTP статус код
     * @return Mono<Void> - завершенный ответ
     */
    private Mono<Void> onError(ServerWebExchange exchange, String message, HttpStatus httpStatus) {
        // Mono<Void> - асинхронная операция без результата

        exchange.getResponse().setStatusCode(httpStatus);
        // Устанавливаем HTTP статус ответа (обычно 401 Unauthorized)

        return exchange.getResponse().setComplete();
        // setComplete() - завершаем ответ и отправляем клиенту
        // Тело ответа будет пустым
        // В реальном проекте лучше отправлять JSON с ошибкой
    }

    /**
     * Определяет порядок выполнения фильтра
     * @return порядок (0 = средний приоритет)
     */
    @Override
    public int getOrder() {
        // Порядок выполнения фильтра

        return 0;
        // 0 - средний приоритет
        // Выполнится после RateLimitingFilter (у него -1)
        // Сначала проверяем rate limit, потом аутентификацию
    }
}
