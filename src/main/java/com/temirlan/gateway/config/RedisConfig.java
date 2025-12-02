package com.temirlan.gateway.config;

// Импорты для настройки Redis
import org.springframework.context.annotation.Bean;
// @Bean для создания управляемых Spring объектов

import org.springframework.context.annotation.Configuration;
// @Configuration для конфигурационного класса

import org.springframework.context.annotation.Primary;
// @Primary для указания предпочтительного bean'a

import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
// ReactiveRedisConnectionFactory - фабрика для создания реактивных подключений к Redis
// Реактивные подключения работают асинхронно, не блокируют потоки

import org.springframework.data.redis.core.ReactiveRedisTemplate;
// ReactiveRedisTemplate - реактивный клиент для работы с Redis
// Позволяет выполнять команды Redis асинхронно

import org.springframework.data.redis.serializer.RedisSerializationContext;
// RedisSerializationContext - контекст для сериализации данных
// Определяет как конвертировать Java объекты в байты для Redis

import org.springframework.data.redis.serializer.StringRedisSerializer;
// StringRedisSerializer - сериализатор для строк
// Конвертирует String в байты и обратно

/**
 * Конфигурация Redis
 * Настраивает реактивный клиент для работы с Redis
 * Redis используется для Rate Limiting (хранение счетчиков запросов)
 */
@Configuration
// @Configuration - Spring сканирует этот класс при старте
public class RedisConfig {

    /**
     * Создает реактивный Redis template для работы со строками
     * @param factory - фабрика подключений (Spring передаст автоматически)
     * @return настроенный ReactiveRedisTemplate
     */
    @Bean
    @Primary
    // @Bean - создает объект управляемый Spring
    // @Primary - делает этот bean приоритетным при наличии нескольких кандидатов
    // Spring автоматически подключит этот bean в RateLimitingFilter
    public ReactiveRedisTemplate<String, String> reactiveRedisTemplate(
            ReactiveRedisConnectionFactory factory
            // ReactiveRedisConnectionFactory - параметр
            // factory - создает подключения к Redis
            // Spring автоматически найдет и передаст этот объект
            // Он создается автоматически из настроек в application.yml
    ) {

        StringRedisSerializer serializer = new StringRedisSerializer();
        // StringRedisSerializer - сериализатор для строк
        // new StringRedisSerializer() - создаем новый экземпляр
        // serializer - будет конвертировать String в байты для Redis
        // Когда пишем в Redis: String -> байты
        // Когда читаем из Redis: байты -> String

        RedisSerializationContext<String, String> context =
                // RedisSerializationContext<String, String> - контекст сериализации
                // <String, String> - тип ключа и значения (оба String)
                // context - хранит настройки как сериализовать данные

                RedisSerializationContext
                        .<String, String>newSerializationContext(serializer)
                        // newSerializationContext() - создает новый контекст
                        // <String, String> - указываем типы ключа и значения
                        // (serializer) - используем StringRedisSerializer по умолчанию

                        .key(serializer)
                        // key(serializer) - как сериализовать КЛЮЧИ
                        // Наши ключи - строки типа "rate_limit:192.168.1.1"

                        .value(serializer)
                        // value(serializer) - как сериализовать ЗНАЧЕНИЯ
                        // Наши значения - строки (числа в виде строк, например "5")

                        .hashKey(serializer)
                        // hashKey(serializer) - для хеш структур Redis
                        // Хеши в Redis - словари внутри одного ключа
                        // Мы не используем, но настраиваем на всякий случай

                        .hashValue(serializer)
                        // hashValue(serializer) - значения в хеш структурах

                        .build();
                        // build() - создает финальный контекст сериализации

        return new ReactiveRedisTemplate<>(factory, context);
        // new ReactiveRedisTemplate<>() - создаем реактивный Redis template
        // factory - фабрика подключений
        // context - контекст сериализации
        // Возвращаем готовый template для использования в приложении
        // Этот template можно внедрить в любой класс (например RateLimitingFilter)
    }
}

/*
 * Пояснение: Зачем нужен этот конфиг?
 *
 * 1. Spring Boot автоматически настраивает Redis подключение
 *    из application.yml (host, port, password)
 *
 * 2. НО нам нужна реактивная версия (асинхронная)
 *    для работы с WebFlux Gateway
 *
 * 3. Мы создаем ReactiveRedisTemplate<String, String>
 *    - String ключи (например "rate_limit:192.168.1.1")
 *    - String значения (например "5" - количество запросов)
 *
 * 4. StringRedisSerializer конвертирует строки в байты
 *    Redis хранит все в виде байтов, нужна конвертация
 *
 * 5. Этот bean автоматически внедряется в RateLimitingFilter
 *    через конструктор (Dependency Injection)
 *
 * Как это работает вместе:
 * - application.yml -> Redis connection
 * - RedisConfig -> ReactiveRedisTemplate
 * - RateLimitingFilter -> использует template для increment/expire
 */
