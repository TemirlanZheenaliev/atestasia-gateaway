package com.temirlan.gateway.filter;

// Импорты для работы с Gateway фильтрами
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
// GatewayFilterChain - цепочка фильтров, через которые проходит запрос
// Каждый фильтр обрабатывает запрос и передает следующему

import org.springframework.cloud.gateway.filter.GlobalFilter;
// GlobalFilter - интерфейс для создания глобальных фильтров
// Глобальные фильтры применяются ко всем маршрутам автоматически

import org.springframework.core.Ordered;
// Ordered - интерфейс для определения порядка выполнения фильтров

import org.springframework.data.redis.core.ReactiveRedisTemplate;
// ReactiveRedisTemplate - реактивный клиент для работы с Redis
// Реактивный = работает асинхронно, не блокируя поток

import org.springframework.http.HttpStatus;
// HttpStatus - HTTP статус коды (200 OK, 404 Not Found, 429 Too Many Requests и т.д.)

import org.springframework.stereotype.Component;
// @Component - помечает класс для автоматического создания Spring'ом

import org.springframework.web.server.ServerWebExchange;
// ServerWebExchange - контекст HTTP запроса/ответа в реактивном стиле
// Содержит всю информацию о запросе и позволяет формировать ответ

import reactor.core.publisher.Mono;
// Mono - реактивный тип для 0 или 1 элемента
// Mono<Void> - операция без возврата значения
// Mono<String> - операция возвращающая строку
// Работает асинхронно!

import java.time.Duration;
// Duration - представляет временной промежуток (секунды, минуты и т.д.)

/**
 * Фильтр для ограничения частоты запросов (Rate Limiting)
 * Защищает API от перегрузки и DDoS атак
 * Использует Redis для хранения счетчиков запросов
 */
@Component
// Spring создаст единственный экземпляр этого класса
public class RateLimitingFilter implements GlobalFilter, Ordered {
    // implements - реализует интерфейсы
    // GlobalFilter - обязывает создать метод filter()
    // Ordered - обязывает создать метод getOrder()

    private final ReactiveRedisTemplate<String, String> redisTemplate;
    // final - значение можно присвоить только один раз (обычно в конструкторе)
    // ReactiveRedisTemplate<String, String> - ключ и значение типа String
    // redisTemplate - клиент для работы с Redis

    private static final int MAX_REQUESTS_PER_MINUTE = 10;
    // static - переменная принадлежит классу, а не экземпляру
    // final - константа, значение нельзя изменить
    // MAX_REQUESTS_PER_MINUTE - максимум 10 запросов в минуту
    // Если больше - вернем ошибку 429 Too Many Requests

    /**
     * Конструктор для внедрения зависимостей
     * @param redisTemplate - клиент Redis (Spring автоматически передаст)
     */
    public RateLimitingFilter(ReactiveRedisTemplate<String, String> redisTemplate) {
        // Конструктор принимает redisTemplate как параметр
        // Spring автоматически найдет и передаст нужный объект (Dependency Injection)

        this.redisTemplate = redisTemplate;
        // this.redisTemplate - поле класса
        // redisTemplate - параметр конструктора
        // this - ссылка на текущий объект
        // Присваиваем переданный параметр в поле класса
    }

    /**
     * Главный метод фильтра - обрабатывает каждый запрос
     * @param exchange - контекст запроса/ответа
     * @param chain - цепочка следующих фильтров
     * @return Mono<Void> - асинхронная операция без результата
     */
    @Override
    // @Override - переопределяем метод из интерфейса GlobalFilter
    // Компилятор проверит что метод действительно переопределяет родительский
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // Mono<Void> - метод возвращает асинхронный результат (без данных)
        // ServerWebExchange exchange - текущий HTTP запрос
        // GatewayFilterChain chain - следующие фильтры в цепочке

        String clientIp = exchange.getRequest().getRemoteAddress().getAddress().getHostAddress();
        // exchange.getRequest() - получаем объект запроса
        // getRemoteAddress() - получаем адрес клиента
        // getAddress() - получаем IP адрес
        // getHostAddress() - конвертируем в строку (например "192.168.1.1")
        // clientIp - IP адрес клиента, используем как идентификатор

        String key = "rate_limit:" + clientIp;
        // key - ключ для хранения в Redis
        // "rate_limit:192.168.1.1" - будет храниться счетчик запросов для этого IP
        // + - конкатенация (склеивание) строк

        return redisTemplate.opsForValue()
                // opsForValue() - операции со строковыми значениями в Redis
                // Возвращает ReactiveValueOperations для работы со значениями

                .increment(key)
                // increment(key) - увеличивает значение по ключу на 1
                // Если ключа нет - создаст и установит 1
                // Возвращает Mono<Long> - новое значение счетчика
                // Операция атомарная - безопасна при многопоточности

                .flatMap(count -> {
                    // flatMap - преобразует результат в новый Mono
                    // count - текущее количество запросов (Long)
                    // -> - лямбда выражение (анонимная функция)
                    // { } - тело функции

                    if (count == 1) {
                        // Если это первый запрос от этого IP

                        redisTemplate.expire(key, Duration.ofMinutes(1)).subscribe();
                        // expire() - устанавливает время жизни ключа
                        // Duration.ofMinutes(1) - 1 минута
                        // subscribe() - запускает асинхронную операцию
                        // Через 1 минуту ключ автоматически удалится из Redis
                    }

                    if (count > MAX_REQUESTS_PER_MINUTE) {
                        // Если превышен лимит запросов
                        // count > MAX_REQUESTS_PER_MINUTE означает больше 10 запросов

                        exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
                        // getResponse() - получаем объект ответа
                        // setStatusCode() - устанавливаем HTTP статус
                        // HttpStatus.TOO_MANY_REQUESTS - код 429
                        // Это стандартный код для "слишком много запросов"

                        return exchange.getResponse().setComplete();
                        // setComplete() - завершаем ответ, отправляем клиенту
                        // return - возвращаем Mono<Void>
                        // Запрос НЕ попадет дальше по цепочке фильтров
                    }

                    return chain.filter(exchange);
                    // Если все ОК - передаем запрос дальше по цепочке
                    // chain.filter() - вызывает следующий фильтр
                    // Запрос продолжит обработку
                })
                .onErrorResume(e -> {
                    // onErrorResume - обработка ошибок
                    // e - объект исключения (Exception)
                    // Если Redis недоступен - не блокируем запрос

                    System.err.println("Redis error: " + e.getMessage());
                    // System.err - поток для вывода ошибок в консоль
                    // println() - печатает строку и переводит строку
                    // e.getMessage() - получаем сообщение об ошибке

                    return chain.filter(exchange);
                    // При ошибке Redis - пропускаем запрос
                    // Лучше не блокировать сервис из-за проблем с Redis
                });
    }

    /**
     * Определяет порядок выполнения фильтра
     * Меньшее число = выполняется раньше
     * @return порядок выполнения
     */
    @Override
    // Переопределяем метод из интерфейса Ordered
    public int getOrder() {
        // int - целое число
        // Возвращаемое значение определяет порядок

        return -1;
        // -1 означает высокий приоритет
        // Этот фильтр выполнится РАНЬШЕ других
        // Важно проверить rate limit до аутентификации и других проверок
    }
}
