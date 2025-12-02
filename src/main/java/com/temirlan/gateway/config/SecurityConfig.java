package com.temirlan.gateway.config;

// Импорты для настройки безопасности
import org.springframework.context.annotation.Bean;
// @Bean - говорит Spring создать и управлять этим объектом
// Bean - это объект который создается и управляется Spring контейнером

import org.springframework.context.annotation.Configuration;
// @Configuration - помечает класс как конфигурационный
// Spring сканирует такие классы и выполняет методы с @Bean

import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
// @EnableWebFluxSecurity - включает безопасность для WebFlux
// WebFlux - реактивный веб фреймворк (Gateway работает на WebFlux, не на MVC!)

import org.springframework.security.config.web.server.ServerHttpSecurity;
// ServerHttpSecurity - класс для настройки безопасности в WebFlux
// Аналог HttpSecurity из обычного Spring Security

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
// BCryptPasswordEncoder - кодировщик паролей с использованием BCrypt алгоритма
// BCrypt - криптографический алгоритм для безопасного хеширования паролей
// Автоматически добавляет "соль" и использует много итераций

import org.springframework.security.crypto.password.PasswordEncoder;
// PasswordEncoder - интерфейс для кодирования паролей

import org.springframework.security.web.server.SecurityWebFilterChain;
// SecurityWebFilterChain - цепочка фильтров безопасности
// Определяет какие запросы проверять, а какие пропускать

/**
 * Конфигурация Spring Security для Gateway
 * Настраивает правила безопасности и кодирование паролей
 */
@Configuration
// @Configuration говорит Spring что это конфигурационный класс
// Spring будет искать здесь методы с @Bean

@EnableWebFluxSecurity
// @EnableWebFluxSecurity включает систему безопасности для реактивных приложений
// Gateway использует WebFlux (реактивный), а не обычный Spring MVC

public class SecurityConfig {

    /**
     * Настраивает цепочку фильтров безопасности
     * Определяет какие URL доступны всем, а какие требуют аутентификации
     * @param http - объект для конфигурации безопасности
     * @return настроенная цепочка фильтров
     */
    @Bean
    // @Bean - Spring создаст этот объект и будет управлять им
    // Метод вызовется один раз при старте приложения
    // Результат (SecurityWebFilterChain) будет доступен для внедрения в другие классы
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        // SecurityWebFilterChain - возвращаемый тип (цепочка фильтров)
        // ServerHttpSecurity http - параметр, Spring передаст автоматически

        return http
                // http - начинаем конфигурацию

                .csrf(csrf -> csrf.disable())
                // CSRF (Cross-Site Request Forgery) - защита от поддельных запросов
                // csrf -> csrf.disable() - лямбда выражение для отключения CSRF
                // Отключаем потому что:
                // 1. Используем JWT (не cookies) - CSRF не актуален
                // 2. Gateway обычно работает с API (не с браузерными формами)
                // 3. REST API обычно stateless - не хранит сессии
                // В браузерных приложениях с cookies CSRF ОБЯЗАТЕЛЕН!

                .authorizeExchange(exchange -> exchange
                        // authorizeExchange - настройка правил авторизации
                        // exchange - представляет HTTP обмен (запрос-ответ)
                        // Лямбда позволяет настроить правила

                        .pathMatchers("/auth/**").permitAll()
                        // pathMatchers - выбирает пути по паттерну
                        // "/auth/**" - все пути начинающиеся с /auth/
                        // ** - любая глубина вложенности (/auth/login, /auth/register/confirm и т.д.)
                        // permitAll() - разрешить всем без аутентификации
                        // Логин и регистрация должны быть доступны всем!

                        .pathMatchers("/actuator/**").permitAll()
                        // Разрешаем доступ к Actuator endpoints без аутентификации
                        // Actuator - мониторинг и управление приложением
                        // В продакшене лучше защитить или ограничить доступ!

                        .anyExchange().authenticated()
                        // anyExchange() - все остальные запросы
                        // authenticated() - требуют аутентификации
                        // Если пользователь не залогинен - вернется 401 Unauthorized
                )

                .httpBasic(httpBasic -> httpBasic.disable())
                // httpBasic - HTTP Basic Authentication (username:password в заголовке)
                // disable() - отключаем, потому что используем JWT
                // HTTP Basic небезопасен - передает пароль в каждом запросе!

                .formLogin(formLogin -> formLogin.disable())
                // formLogin - форма логина (HTML страница)
                // disable() - отключаем, это REST API, не веб приложение
                // Форма логина нужна только для браузерных приложений

                .build();
                // build() - создает финальный объект SecurityWebFilterChain
                // Собирает всю конфигурацию которую мы настроили выше
    }

    /**
     * Создает кодировщик паролей
     * BCrypt автоматически добавляет соль и использует много итераций
     * @return кодировщик паролей
     */
    @Bean
    // @Bean - Spring управляет этим объектом
    // Можем внедрить PasswordEncoder в любой класс через конструктор
    public PasswordEncoder passwordEncoder() {
        // PasswordEncoder - интерфейс для работы с паролями
        // Имеет методы encode() и matches()

        return new BCryptPasswordEncoder();
        // BCryptPasswordEncoder - реализация PasswordEncoder
        // new - создаем новый объект
        // BCrypt - современный алгоритм хеширования паролей
        // Преимущества BCrypt:
        // 1. Автоматическая генерация соли (salt) - защита от rainbow tables
        // 2. Адаптивный - можно увеличить сложность при росте мощности компьютеров
        // 3. Медленный - защита от brute force атак
        // 4. Каждый раз генерирует разный хеш для одного пароля!
        // Пример использования:
        // String hashed = passwordEncoder.encode("myPassword123");
        // boolean matches = passwordEncoder.matches("myPassword123", hashed);
    }
}
