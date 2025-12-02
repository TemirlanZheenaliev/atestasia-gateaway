package com.temirlan.gateway.util;

// Импорты для работы с JWT токенами
import io.jsonwebtoken.Claims;
// Claims - контейнер для данных внутри JWT токена
// Содержит информацию о пользователе, время истечения и т.д.

import io.jsonwebtoken.Jwts;
// Jwts - главный класс библиотеки для создания и парсинга JWT

import io.jsonwebtoken.SignatureAlgorithm;
// SignatureAlgorithm - алгоритм для подписи токена (например HS256)

import io.jsonwebtoken.io.Decoders;
// Decoders - для декодирования строк (например Base64)

import io.jsonwebtoken.security.Keys;
// Keys - для работы с криптографическими ключами

import org.springframework.beans.factory.annotation.Value;
// @Value - для получения значений из application.yml

import org.springframework.stereotype.Component;
// @Component - помечает класс как Spring компонент для автоматического создания

import javax.crypto.SecretKey;
// SecretKey - интерфейс для секретного ключа шифрования

import java.util.Date;
// Date - класс для работы с датой и временем

import java.util.HashMap;
// HashMap - структура данных "ключ-значение" (словарь/карта)

import java.util.Map;
// Map - интерфейс для работы со структурами "ключ-значение"

import java.util.function.Function;
// Function - функциональный интерфейс для работы с лямбда-выражениями

/**
 * Утилита для работы с JWT токенами
 * Отвечает за создание, валидацию и извлечение данных из токенов
 */
@Component
// @Component говорит Spring создать единственный экземпляр этого класса (singleton)
// Spring автоматически управляет его жизненным циклом
// Мы можем "внедрить" этот класс в другие классы через @Autowired
public class JwtUtil {

    @Value("${jwt.secret}")
    // @Value читает значение из application.yml по ключу jwt.secret
    // ${...} - синтаксис для обращения к свойствам конфигурации
    private String secret;
    // Секретный ключ для подписи токенов
    // Должен храниться в безопасности! Никому не показывать!

    @Value("${jwt.expiration}")
    // Читаем время жизни токена из конфигурации
    private long expiration;
    // Время в миллисекундах, через которое токен станет недействительным
    // Обычно 1-24 часа

    /**
     * Извлечь username из токена
     * @param token - JWT токен
     * @return username пользователя
     */
    public String extractUsername(String token) {
        // Метод возвращает String (username)
        // Принимает параметр token типа String

        return extractClaim(token, Claims::getSubject);
        // extractClaim - наш метод ниже для извлечения конкретного поля
        // Claims::getSubject - method reference (ссылка на метод)
        // Subject в JWT - это обычно username или ID пользователя
        // :: - синтаксис для передачи метода как параметра
    }

    /**
     * Извлечь дату истечения токена
     * @param token - JWT токен
     * @return дата когда токен станет недействительным
     */
    public Date extractExpiration(String token) {
        // Возвращаем Date (дату)

        return extractClaim(token, Claims::getExpiration);
        // getExpiration - получает время истечения из токена
    }

    /**
     * Универсальный метод для извлечения любого поля из токена
     * @param token - JWT токен
     * @param claimsResolver - функция которая извлекает нужное поле
     * @param <T> - обобщенный тип (generic) - может быть любым типом
     * @return значение нужного поля
     */
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        // <T> - означает что метод работает с любым типом данных (String, Date, Integer и т.д.)
        // Function<Claims, T> - функция которая принимает Claims и возвращает T
        // claimsResolver - название параметра функции

        final Claims claims = extractAllClaims(token);
        // final - значение переменной нельзя изменить после присвоения
        // extractAllClaims - получаем все данные из токена

        return claimsResolver.apply(claims);
        // apply - выполняет переданную функцию с параметром claims
        // Возвращает результат работы функции
    }

    /**
     * Извлечь все данные из токена
     * @param token - JWT токен
     * @return объект Claims со всеми данными
     */
    private Claims extractAllClaims(String token) {
        // private - метод доступен только внутри этого класса

        return Jwts
                // Jwts - точка входа в библиотеку JWT

                .parser()
                // parser() - создает парсер для разбора токена

                .verifyWith(getSignInKey())
                // verifyWith - проверяет подпись токена нашим секретным ключом
                // Если подпись не совпадает - токен подделан!

                .build()
                // build() - завершает настройку парсера и создает его

                .parseSignedClaims(token)
                // parseSignedClaims - разбирает токен и проверяет подпись
                // Если токен невалидный - выбросит исключение

                .getPayload();
                // getPayload() - извлекает полезную нагрузку (данные) из токена
                // Это и есть Claims - все данные о пользователе
    }

    /**
     * Проверить истек ли токен
     * @param token - JWT токен
     * @return true если токен просрочен, false если еще действителен
     */
    private Boolean isTokenExpired(String token) {
        // Boolean - обертка над примитивом boolean
        // Может быть true, false или null

        return extractExpiration(token).before(new Date());
        // extractExpiration(token) - получаем дату истечения токена
        // new Date() - создает объект с текущим временем
        // before() - проверяет что дата истечения раньше текущей даты
        // Если раньше - значит токен просрочен (true)
    }

    /**
     * Сгенерировать новый JWT токен для пользователя
     * @param username - имя пользователя
     * @return JWT токен строкой
     */
    public String generateToken(String username) {
        // public - метод доступен из других классов
        // Возвращает String (токен)

        Map<String, Object> claims = new HashMap<>();
        // Map<String, Object> - словарь где ключ String, значение любой Object
        // HashMap - конкретная реализация Map
        // new HashMap<>() - создает пустой словарь
        // claims - дополнительные данные которые хотим положить в токен

        return createToken(claims, username);
        // Вызываем метод для создания токена
        // Передаем пустые claims и username
    }

    /**
     * Создать JWT токен с указанными данными
     * @param claims - дополнительные данные для токена
     * @param subject - основной идентификатор (обычно username)
     * @return JWT токен строкой
     */
    private String createToken(Map<String, Object> claims, String subject) {
        // Map<String, Object> claims - словарь с данными
        // String subject - username пользователя

        return Jwts.builder()
                // builder() - создает построитель токена
                // Паттерн Builder позволяет пошагово настроить токен

                .claims(claims)
                // Добавляем дополнительные данные в токен
                // Это может быть роль, email, ID и т.д.

                .subject(subject)
                // subject - главный идентификатор (username)
                // Это обязательное поле JWT

                .issuedAt(new Date(System.currentTimeMillis()))
                // issuedAt - время создания токена
                // System.currentTimeMillis() - текущее время в миллисекундах
                // new Date(...) - создает объект Date из миллисекунд

                .expiration(new Date(System.currentTimeMillis() + expiration))
                // expiration - время когда токен станет недействительным
                // Текущее время + срок жизни токена

                .signWith(getSignInKey())
                // signWith - подписываем токен нашим секретным ключом
                // Подпись гарантирует что токен не был изменен

                .compact();
                // compact() - собирает все части и создает финальную строку токена
                // Возвращает строку вида: xxxxx.yyyyy.zzzzz
                // Это и есть JWT токен!
    }

    /**
     * Валидировать токен
     * @param token - JWT токен
     * @param username - имя пользователя для проверки
     * @return true если токен валидный, false если нет
     */
    public Boolean validateToken(String token, String username) {
        // Метод проверяет что токен действителен

        final String extractedUsername = extractUsername(token);
        // Извлекаем username из токена

        return (extractedUsername.equals(username) && !isTokenExpired(token));
        // Проверяем два условия:
        // 1. extractedUsername.equals(username) - username из токена совпадает с переданным
        // 2. !isTokenExpired(token) - токен НЕ просрочен (! означает отрицание)
        // && - логическое И (оба условия должны быть true)
        // Возвращаем true только если оба условия выполнены
    }

    /**
     * Получить секретный ключ для подписи
     * @return SecretKey объект
     */
    private SecretKey getSignInKey() {
        // private - используется только внутри класса
        // SecretKey - тип криптографического ключа

        byte[] keyBytes = Decoders.BASE64.decode(secret);
        // secret - наша секретная строка из конфигурации
        // Decoders.BASE64.decode() - декодирует строку из Base64 в массив байтов
        // byte[] - массив байтов (примитивный тип для двоичных данных)
        // Base64 - способ кодирования двоичных данных в текст

        return Keys.hmacShaKeyFor(keyBytes);
        // Keys.hmacShaKeyFor() - создает криптографический ключ из байтов
        // HMAC-SHA - алгоритм для создания подписи
        // Этот ключ используется для подписи и проверки токенов
    }
}
