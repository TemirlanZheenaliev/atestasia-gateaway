# Инструкция по тестированию API Gateway через веб-интерфейс

## Что было добавлено

В проект добавлен веб-интерфейс для тестирования всех функций API Gateway:
- JWT аутентификация (регистрация, вход, проверка токена)
- Тестирование маршрутов Gateway
- Проверка Rate Limiting
- CORS конфигурация для работы с фронтендом

## Изменения в коде

### 1. SecurityConfig.java
Добавлена полная конфигурация CORS для работы с фронтендом:

```java
@Bean
public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();
    configuration.setAllowedOriginPatterns(Arrays.asList("*"));
    configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
    configuration.setAllowedHeaders(Arrays.asList("*"));
    configuration.setAllowCredentials(true);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);
    return source;
}
```

**Почему это важно:**
- Без CORS браузер блокирует запросы с фронтенда (localhost:8888) к API (localhost:8090)
- Spring Security по умолчанию блокирует preflight запросы (OPTIONS)
- Настройка позволяет фронтенду безопасно взаимодействовать с API

### 2. Структура frontend/

```
frontend/
├── index.html - веб-интерфейс для тестирования
└── README.md  - краткая инструкция
```

## Как запустить и протестировать

### Шаг 1: Запуск Gateway

Убедитесь что Gateway запущен на порту 8090:

```bash
mvn spring-boot:run
```

Или через WebStorm/IntelliJ IDEA: Run → Run 'GatewayApplication'

Проверка:
```bash
curl http://localhost:8090/actuator/health
```

### Шаг 2: Запуск фронтенда

Откройте терминал в папке проекта и запустите локальный HTTP сервер:

```bash
cd frontend
python3 -m http.server 8888
```

Фронтенд будет доступен по адресу: **http://localhost:8888**

### Шаг 3: Тестирование функций

#### 3.1 Регистрация пользователя

1. Откройте http://localhost:8888 в браузере
2. В разделе "Аутентификация" найдите форму "Регистрация"
3. Введите:
   - Username: `testuser`
   - Password: `test123`
4. Нажмите кнопку "Регистрация"
5. Должно появиться сообщение: "User registered successfully. Please login."

**Что происходит:**
- POST запрос на `http://localhost:8090/auth/register`
- AuthController создает пользователя (в реальном приложении - сохранение в БД)
- Возвращается статус 201 Created

#### 3.2 Вход в систему

1. В форме "Логин" введите те же данные:
   - Username: `testuser`
   - Password: `test123`
2. Нажмите кнопку "Войти"
3. Должен появиться JWT токен вверху страницы
4. Токен автоматически сохраняется в localStorage браузера

**Что происходит:**
- POST запрос на `http://localhost:8090/auth/login`
- JwtUtil генерирует JWT токен с username внутри
- Токен возвращается клиенту и сохраняется
- Токен действителен 1 час (3600000 мс)

**Пример ответа:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ0ZXN0dXNlciIsImlhdCI6MTczMzIzNDU2NywiZXhwIjoxNzMzMjM4MTY3fQ.xyz...",
  "username": "testuser",
  "message": "Login successful",
  "expiresIn": 3600000
}
```

#### 3.3 Валидация токена

1. После входа нажмите кнопку "Проверить токен"
2. Должно появиться сообщение: "Token is valid for user: testuser"

**Что происходит:**
- GET запрос на `http://localhost:8090/auth/validate`
- Заголовок: `Authorization: Bearer <token>`
- JwtAuthenticationFilter проверяет токен
- Возвращается информация о валидности

#### 3.4 Тестирование маршрутов Gateway

Gateway перенаправляет запросы к микросервисам:
- `/api/users/**` → http://localhost:8081
- `/api/products/**` → http://localhost:8082
- `/api/orders/**` → http://localhost:8083

**Тестирование:**

1. В разделе "Тестирование маршрутов Gateway":
   - Метод: GET
   - URL: `/api/users/1`
2. Нажмите "Отправить запрос"

**Ожидаемый результат:**
- Если сервис запущен на 8081 - вернет данные пользователя
- Если сервис НЕ запущен - ошибка подключения (это нормально для демо)

**Что происходит:**
1. Запрос идет на Gateway: `http://localhost:8090/api/users/1`
2. JwtAuthenticationFilter проверяет токен
3. Gateway находит маршрут: `Path=/api/users/**`
4. StripPrefix=2 убирает `/api/users` → остается `/1`
5. Gateway перенаправляет на: `http://localhost:8081/1`

#### 3.5 Тестирование без токена

1. Нажмите кнопку "Отправить без токена"
2. Должна появиться ошибка 401 Unauthorized

**Что происходит:**
- JwtAuthenticationFilter не находит заголовок Authorization
- Spring Security блокирует запрос (все endpoints кроме /auth/** требуют аутентификации)
- Возвращается 401

#### 3.6 Тестирование Rate Limiting

1. Быстро нажимайте кнопку "GET /api/users/1" много раз подряд
2. После нескольких запросов должна появиться ошибка 429 Too Many Requests

**Что происходит:**
- RateLimitingFilter ограничивает количество запросов
- Redis хранит счетчик запросов по IP адресу
- При превышении лимита возвращается 429

**Настройки Rate Limiting** (можно изменить в RateLimitingFilter.java):
```java
private static final int MAX_REQUESTS_PER_MINUTE = 10;
```

## Быстрые тесты

В разделе "Быстрые тесты" есть готовые кнопки для тестирования всех маршрутов:

**User Service:**
- GET /api/users/1
- GET /api/users/list

**Product Service:**
- GET /api/products/1
- GET /api/products/list

**Order Service:**
- GET /api/orders/1
- GET /api/orders/list

Нажимайте на кнопки для быстрого тестирования. Результаты отображаются внизу.

## Архитектура потока запроса

```
Браузер (localhost:8888)
    ↓
[CORS Preflight - OPTIONS]
    ↓
Gateway (localhost:8090) → SecurityConfig CORS
    ↓
[JWT Authentication Filter]
    ↓ (проверка токена)
[Rate Limiting Filter]
    ↓ (проверка лимита в Redis)
AuthController OR Gateway Routes
    ↓
Микросервисы (8081, 8082, 8083)
```

## Структура JWT токена

JWT состоит из трех частей (разделенных точками):

```
eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ0ZXN0dXNlciIsImlhdCI6MTczMzIzNDU2NywiZXhwIjoxNzMzMjM4MTY3fQ.signature
    ↑                           ↑                                                      ↑
  Header                      Payload                                              Signature
```

**Header:**
```json
{
  "alg": "HS256"
}
```

**Payload:**
```json
{
  "sub": "testuser",           // username
  "iat": 1733234567,           // issued at (время создания)
  "exp": 1733238167            // expiration (время истечения)
}
```

**Signature:**
- Подпись создается с использованием секретного ключа из application.yml
- Гарантирует что токен не был изменен

## Отладка проблем

### Ошибка CORS

**Проблема:** "Access to fetch... has been blocked by CORS policy"

**Решение:**
- Проверьте что в SecurityConfig.java есть метод `corsConfigurationSource()`
- Убедитесь что Gateway перезапущен после изменений
- Проверьте что фронтенд запущен на 8888, а Gateway на 8090

### Ошибка 401 Unauthorized

**Проблема:** Запросы возвращают 401 даже с токеном

**Решение:**
- Проверьте что токен сохранен (должен отображаться вверху страницы)
- Нажмите "Проверить токен" чтобы убедиться что токен валидный
- Токен истекает через 1 час - войдите заново

### Ошибка подключения к маршрутам

**Проблема:** "ERR_CONNECTION_REFUSED" при тестировании /api/users/*

**Решение:**
- Это нормально если микросервисы на портах 8081-8083 не запущены
- Gateway работает правильно, просто целевой сервис недоступен
- Для полного тестирования нужно запустить микросервисы

### Redis не запущен

**Проблема:** Ошибка подключения к Redis при старте Gateway

**Решение:**
```bash
# Запустить Redis
redis-server

# Или через Docker
docker run -d -p 6379:6379 redis:latest

# Проверить подключение
redis-cli ping
# Ответ: PONG
```

## Очистка токена

Чтобы протестировать заново:
1. Нажмите кнопку "Очистить токен" вверху страницы
2. Токен удалится из localStorage
3. Можете войти заново или протестировать запросы без токена

## Файлы проекта

### SecurityConfig.java
**Изменения:**
- Добавлен импорт CORS классов
- Добавлен метод `corsConfigurationSource()`
- Включена CORS конфигурация в `securityWebFilterChain`

### frontend/index.html
**Возможности:**
- Адаптивный дизайн
- Автосохранение токена в localStorage
- Подсветка успешных/ошибочных ответов
- Форматированный JSON вывод
- Быстрые тесты для всех маршрутов

## Коммит изменений

Все изменения готовы для коммита:

```bash
git status
# Изменено: SecurityConfig.java
# Добавлено: frontend/

git add .
git commit -m "Add frontend test client and CORS configuration"
git push
```

## Дальнейшее развитие

Возможные улучшения:

1. **Добавить реальную базу данных:**
   - Сохранение пользователей в PostgreSQL/MySQL
   - Хеширование паролей через BCrypt
   - Проверка существования username

2. **Расширить функционал:**
   - Refresh tokens
   - Роли и права доступа (ROLE_USER, ROLE_ADMIN)
   - Email подтверждение регистрации

3. **Улучшить фронтенд:**
   - React/Vue.js приложение
   - Визуализация метрик
   - История запросов

4. **Мониторинг:**
   - Grafana + Prometheus для метрик
   - ELK Stack для логов
   - Jaeger для трейсинга

## Полезные ссылки

- Spring Cloud Gateway: https://spring.io/projects/spring-cloud-gateway
- JWT: https://jwt.io/
- CORS: https://developer.mozilla.org/en-US/docs/Web/HTTP/CORS
- Redis: https://redis.io/

## Заключение

Теперь у вас есть полноценный тестовый клиент для проверки всех функций Gateway:
- ✅ JWT аутентификация
- ✅ CORS настроен правильно
- ✅ Маршрутизация работает
- ✅ Rate Limiting включен
- ✅ Удобный веб-интерфейс

Используйте этот фронтенд для демонстрации работы вашего API Gateway!
