# Архитектура API Gateway

## Обзор системы

```
┌─────────────────────────────────────────────────────────────────┐
│                        КЛИЕНТ                                    │
│                   (Browser / Mobile App)                         │
└────────────────────────────┬────────────────────────────────────┘
                             │
                             │ HTTP Request
                             │
                             ▼
┌─────────────────────────────────────────────────────────────────┐
│                    API GATEWAY :8080                             │
│                                                                  │
│  ┌────────────────────────────────────────────────────────┐    │
│  │  1. RateLimitingFilter (Order: -1)                     │    │
│  │     - Проверка лимита запросов (10/минуту)            │    │
│  │     - Использует Redis для хранения счетчиков         │    │
│  └────────────────────────────────────────────────────────┘    │
│                             │                                    │
│                             ▼                                    │
│  ┌────────────────────────────────────────────────────────┐    │
│  │  2. JwtAuthenticationFilter (Order: 0)                 │    │
│  │     - Проверка JWT токена в заголовке                 │    │
│  │     - Валидация подписи и времени истечения           │    │
│  │     - Извлечение username и добавление в заголовки    │    │
│  └────────────────────────────────────────────────────────┘    │
│                             │                                    │
│                             ▼                                    │
│  ┌────────────────────────────────────────────────────────┐    │
│  │  3. Spring Security Filters                            │    │
│  │     - Дополнительные проверки безопасности            │    │
│  └────────────────────────────────────────────────────────┘    │
│                             │                                    │
│                             ▼                                    │
│  ┌────────────────────────────────────────────────────────┐    │
│  │  4. Gateway Routing                                    │    │
│  │     - Проверка predicates (Path matching)             │    │
│  │     - Применение filters (StripPrefix, AddHeader)     │    │
│  │     - Перенаправление к целевому сервису              │    │
│  └────────────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────────┘
                             │
                  ┌──────────┼──────────┐
                  │          │          │
                  ▼          ▼          ▼
         ┌─────────────┬─────────────┬─────────────┐
         │ User Service│Product Svc  │ Order Svc   │
         │   :8081     │   :8082     │   :8083     │
         └─────────────┴─────────────┴─────────────┘
                    Микросервисы
```

## Компоненты системы

### 1. Фильтры (Filters)

#### RateLimitingFilter
```java
Порядок: -1 (выполняется первым)
Назначение: Защита от перегрузки и DDoS
Механизм:
  - Использует IP адрес клиента как ключ
  - Хранит счетчики в Redis
  - Лимит: 10 запросов в минуту на IP
  - Автоматический сброс через TTL Redis
```

**Алгоритм работы:**
```
1. Получить IP клиента (127.0.0.1)
2. Создать ключ Redis: "rate_limit:127.0.0.1"
3. Инкрементировать счетчик: INCR rate_limit:127.0.0.1
4. Если счетчик = 1, установить TTL 60 секунд
5. Если счетчик > 10:
   - Вернуть HTTP 429 Too Many Requests
   - Остановить обработку запроса
6. Иначе:
   - Передать запрос дальше по цепочке
```

#### JwtAuthenticationFilter
```java
Порядок: 0 (выполняется вторым)
Назначение: Аутентификация пользователей через JWT
Механизм:
  - Проверяет заголовок Authorization
  - Извлекает и валидирует JWT токен
  - Добавляет username в заголовки для микросервисов
```

**Алгоритм работы:**
```
1. Проверить путь:
   - Если /auth/**, /actuator/** → Пропустить без проверки
   - Иначе → Продолжить проверку

2. Получить заголовок Authorization
   - Если отсутствует → HTTP 401
   - Если не начинается с "Bearer " → HTTP 401

3. Извлечь токен (убрать "Bearer ")

4. Парсинг токен:
   - Проверить подпись (секретный ключ)
   - Извлечь username
   - Проверить дату истечения

5. Если токен валидный:
   - Добавить заголовок X-Username: {username}
   - Передать дальше

6. Если невалидный:
   - HTTP 401 Unauthorized
```

### 2. Контроллеры (Controllers)

#### AuthController
```
Endpoints:
  - POST /auth/login     → Вход пользователя
  - POST /auth/register  → Регистрация пользователя
  - GET  /auth/validate  → Проверка токена

Не требуют JWT аутентификации!
```

**Поток логина:**
```
1. Получить AuthRequest (username, password)
2. Валидировать через @Valid:
   - username не пустой
   - password не пустой
3. [В продакшене] Проверить в БД:
   - Найти пользователя по username
   - Сравнить хеш пароля
4. Сгенерировать JWT токен:
   - Subject: username
   - IssuedAt: текущее время
   - Expiration: текущее время + 1 час
   - Подпись: HMAC-SHA256 с секретным ключом
5. Вернуть AuthResponse с токеном
```

### 3. Утилиты (Utils)

#### JwtUtil
```
Методы:
  - generateToken(username)        → Создание JWT
  - validateToken(token, username) → Проверка JWT
  - extractUsername(token)         → Извлечение username
  - extractExpiration(token)       → Извлечение даты истечения
```

**Структура JWT токена:**
```
eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.    ← Header (алгоритм, тип)
eyJzdWIiOiJ1c2VyIiwiaWF0IjoxNjE2Mj...   ← Payload (данные)
SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_...   ← Signature (подпись)

Header:
{
  "alg": "HS256",     ← Алгоритм подписи
  "typ": "JWT"        ← Тип токена
}

Payload:
{
  "sub": "john",                    ← Subject (username)
  "iat": 1706280000,                ← Issued At (время создания)
  "exp": 1706283600                 ← Expiration (время истечения)
}

Signature:
HMACSHA256(
  base64UrlEncode(header) + "." + base64UrlEncode(payload),
  secret_key
)
```

### 4. Конфигурация (Config)

#### SecurityConfig
```
Настройки:
  - CSRF: ОТКЛЮЧЕН (используем JWT)
  - HTTP Basic: ОТКЛЮЧЕН
  - Form Login: ОТКЛЮЧЕН
  - Открытые пути: /auth/**, /actuator/**
  - Все остальные: Требуют аутентификации

PasswordEncoder: BCrypt
  - Автоматическая соль
  - Адаптивная сложность
  - Медленное хеширование (защита от brute-force)
```

#### RedisConfig
```
ReactiveRedisTemplate<String, String>
  - Ключ: String ("rate_limit:IP")
  - Значение: String (счетчик)
  - Реактивный: Асинхронные операции
  - Сериализатор: StringRedisSerializer
```

### 5. Обработка ошибок

#### GlobalExceptionHandler
```
@RestControllerAdvice - Перехват всех исключений

Обрабатываемые исключения:
  - WebExchangeBindException  → Ошибки валидации (HTTP 400)
  - Exception                 → Все остальные ошибки (HTTP 500)

Формат ответа: ErrorResponse
{
  "timestamp": "2025-01-26T10:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Detailed error message",
  "path": "/auth/login"
}
```

## Поток данных

### Успешный запрос с аутентификацией

```
1. Клиент → Gateway
   POST /api/users/123
   Authorization: Bearer eyJhbGc...

2. RateLimitingFilter
   ✓ IP: 127.0.0.1
   ✓ Redis: rate_limit:127.0.0.1 = 5
   ✓ 5 < 10 → PASS

3. JwtAuthenticationFilter
   ✓ Path: /api/users/123 → Требует токен
   ✓ Header: Authorization существует
   ✓ Формат: "Bearer ..." → OK
   ✓ Токен распарсен: username = "john"
   ✓ Подпись валидна
   ✓ Не истек
   ✓ Добавлен заголовок: X-Username: john
   ✓ PASS

4. Spring Security
   ✓ Пользователь аутентифицирован
   ✓ PASS

5. Gateway Routing
   ✓ Path: /api/users/123
   ✓ Match: /api/users/** → user-service
   ✓ StripPrefix=2: /123
   ✓ Forward → http://localhost:8081/123
   ✓ Добавлен заголовок: X-Username: john

6. User Service
   ← Получает запрос: GET /123
   ← Заголовок: X-Username: john
   ← Обрабатывает
   → Возвращает данные пользователя

7. Gateway → Клиент
   ← HTTP 200 OK
   ← Body: {"id": 123, "name": "John"}
```

### Запрос без токена (ошибка 401)

```
1. Клиент → Gateway
   POST /api/users/123
   (Без заголовка Authorization)

2. RateLimitingFilter
   ✓ PASS

3. JwtAuthenticationFilter
   ✗ Path: /api/users/123 → Требует токен
   ✗ Header: Authorization отсутствует
   ✗ FAIL → HTTP 401 Unauthorized
   ✗ Остановить обработку

4. Gateway → Клиент
   ← HTTP 401 Unauthorized
   ← (Запрос не дошел до микросервиса)
```

### Превышение лимита (ошибка 429)

```
1. Клиент → Gateway
   POST /auth/login
   (11-й запрос за минуту)

2. RateLimitingFilter
   ✗ IP: 127.0.0.1
   ✗ Redis: rate_limit:127.0.0.1 = 11
   ✗ 11 > 10 → FAIL
   ✗ HTTP 429 Too Many Requests
   ✗ Остановить обработку

3. Gateway → Клиент
   ← HTTP 429 Too Many Requests
   ← (Запрос даже не дошел до аутентификации!)
```

## Маршрутизация (Routing)

### Конфигурация маршрутов

```yaml
routes:
  - id: user-service
    uri: http://localhost:8081
    predicates:
      - Path=/api/users/**
    filters:
      - StripPrefix=2

  - id: product-service
    uri: http://localhost:8082
    predicates:
      - Path=/api/products/**
    filters:
      - StripPrefix=2
```

### Как работает StripPrefix

```
Запрос: GET /api/users/123

1. Path matching:
   /api/users/123 matches /api/users/** → user-service

2. StripPrefix=2:
   Разделить путь по "/": ["", "api", "users", "123"]
   Убрать первые 2 части: ["", "api"]
   Результат: /users/123

3. Но фактически StripPrefix считает так:
   /api/users/123
   Убрать "/api" (1)
   Убрать "/users" (2)
   Результат: /123

4. Forward:
   http://localhost:8081/123
```

### Predicates (Условия маршрутизации)

```
Доступные predicates:
  - Path=/api/**              → Путь запроса
  - Method=GET,POST           → HTTP метод
  - Header=X-Request-Id,\d+   → Наличие заголовка
  - Query=token               → Параметр запроса
  - Host=**.example.com       → Доменное имя
  - After=2023-01-01T00:00:00 → После определенной даты
  - Before=2024-12-31T23:59:59 → До определенной даты
  - Between=...               → В промежутке
  - Cookie=session,abc        → Cookie
  - RemoteAddr=192.168.1.0/24 → IP адрес
```

## Redis структура данных

```
Key Pattern: rate_limit:{IP}
Type: String
Value: Количество запросов
TTL: 60 секунд

Пример:
┌──────────────────────────┬───────┬──────┐
│ Key                      │ Value │ TTL  │
├──────────────────────────┼───────┼──────┤
│ rate_limit:127.0.0.1     │ "5"   │ 45s  │
│ rate_limit:192.168.1.100 │ "3"   │ 52s  │
│ rate_limit:10.0.0.50     │ "11"  │ 12s  │
└──────────────────────────┴───────┴──────┘

Команды Redis:
  INCR rate_limit:127.0.0.1      → Инкремент
  GET rate_limit:127.0.0.1       → Получить значение
  TTL rate_limit:127.0.0.1       → Оставшееся время
  EXPIRE rate_limit:127.0.0.1 60 → Установить TTL
  DEL rate_limit:127.0.0.1       → Удалить
```

## Безопасность

### JWT Security

```
Преимущества JWT:
  ✓ Stateless - сервер не хранит сессии
  ✓ Масштабируемость - любой сервер может проверить токен
  ✓ Подпись - невозможно подделать без ключа
  ✓ Payload - можно хранить данные (username, роли)

Риски:
  ✗ Невозможно отозвать токен до истечения
  ✗ Если секрет утечет - все токены скомпрометированы
  ✗ Payload не зашифрован - видно в Base64

Защита:
  ✓ Короткое время жизни (1 час)
  ✓ Секретный ключ хранится в переменных окружения
  ✓ HTTPS для передачи токенов
  ✓ Refresh tokens для продления сессии
```

### Rate Limiting Security

```
Защищает от:
  ✓ DDoS атак
  ✓ Brute-force на /auth/login
  ✓ Scraping данных
  ✓ Перегрузки API

Ограничения:
  ✗ Легко обойти через прокси (меняется IP)
  ✗ Проблема с NAT (много клиентов = один IP)

Улучшения:
  ✓ Rate limit по username + IP
  ✓ Разные лимиты для разных endpoints
  ✓ Whitelist для доверенных IP
  ✓ Exponential backoff
```

## Мониторинг

### Actuator Endpoints

```
/actuator/health
  → Статус: UP/DOWN
  → Компоненты: Redis, Disk Space
  → Полезно: Health checks, Load balancers

/actuator/gateway/routes
  → Список всех маршрутов
  → Predicates и filters
  → Полезно: Debugging маршрутизации

/actuator/metrics
  → Метрики производительности
  → HTTP запросы, память, CPU
  → Полезно: Grafana, Prometheus

/actuator/info
  → Информация о приложении
  → Версия, Git commit
  → Полезно: DevOps
```

### Логирование

```
DEBUG уровень показывает:
  - Какие фильтры применяются
  - Результат валидации токена
  - Куда перенаправляется запрос
  - Счетчики rate limit
  - Ошибки подключения к сервисам

Пример DEBUG логов:
[RateLimitingFilter] IP=127.0.0.1 count=5 limit=10 PASS
[JwtAuthFilter] Token validation: username=john PASS
[RoutePredicateHandlerMapping] Route matched: user-service
[LoadBalancerClientFilter] Target: localhost:8081
```

## Масштабирование

### Горизонтальное

```
┌──────────┐     ┌──────────────┐
│  Client  │────▶│Load Balancer │
└──────────┘     └──────┬───────┘
                        │
              ┌─────────┼─────────┐
              ▼         ▼         ▼
         ┌─────────┬─────────┬─────────┐
         │Gateway:1│Gateway:2│Gateway:3│
         └────┬────┴────┬────┴────┬────┘
              │         │         │
              └────┬────┴────┬────┘
                   ▼         ▼
              ┌────────┬─────────┐
              │ Redis  │Services │
              └────────┴─────────┘

Преимущества:
  ✓ Высокая доступность
  ✓ Распределение нагрузки
  ✓ Отказоустойчивость

Redis:
  ✓ Shared state для rate limiting
  ✓ Все Gateway читают из одного Redis
  ✓ Redis Cluster для масштабирования
```

### Оптимизация

```
1. Кеширование ответов:
   - Spring Cloud Gateway может кешировать
   - Redis для кеша

2. Connection pooling:
   - Переиспользование подключений
   - Настройка Lettuce pool

3. Асинхронность:
   - WebFlux уже асинхронный
   - Non-blocking IO

4. Rate limit тонкая настройка:
   - Разные лимиты для разных endpoints
   - Whitelist для internal services
```

## Расширение функциональности

### Добавление новых фильтров

```java
@Component
public class CustomLoggingFilter implements GlobalFilter, Ordered {
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // Логирование перед обработкой
        log.info("Request: {} {}",
            exchange.getRequest().getMethod(),
            exchange.getRequest().getURI());

        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            // Логирование после обработки
            log.info("Response: {}",
                exchange.getResponse().getStatusCode());
        }));
    }

    @Override
    public int getOrder() {
        return 1; // После authentication
    }
}
```

### Service Discovery (Eureka)

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: user-service
          uri: lb://USER-SERVICE  # lb = load balanced
          predicates:
            - Path=/api/users/**
```

### Circuit Breaker (Resilience4j)

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: user-service
          uri: http://localhost:8081
          predicates:
            - Path=/api/users/**
          filters:
            - name: CircuitBreaker
              args:
                name: userServiceCB
                fallbackUri: forward:/fallback/users
```

Это полная архитектура вашего API Gateway! 🎯
