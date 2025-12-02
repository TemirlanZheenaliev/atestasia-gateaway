# API Gateway с Rate Limiting и JWT Аутентификацией

Это полнофункциональный API Gateway на Spring Cloud Gateway с:
- ✅ JWT аутентификацией
- ✅ Rate Limiting (ограничение частоты запросов)
- ✅ Маршрутизацией запросов к микросервисам
- ✅ CORS конфигурацией
- ✅ Глобальной обработкой ошибок

## Что делает Gateway?

**Gateway = Умный охранник для микросервисов**
1. Проверяет пропуск (JWT токен) ✅
2. Не пускает спамеров (Rate Limiting - макс 10 запросов/мин) 🚫
3. Показывает дорогу (направляет к нужному микросервису) 🎯

## Технологии

- Java 21
- Spring Boot 3.2.1
- Spring Cloud Gateway
- Spring Security
- Redis (для Rate Limiting)
- JWT (JSON Web Tokens)
- Lombok

## Структура проекта

```
gateway/
├── src/main/java/com/temirlan/gateway/
│   ├── config/              # Конфигурационные классы
│   │   ├── SecurityConfig.java      # Настройка безопасности
│   │   └── RedisConfig.java         # Настройка Redis
│   ├── controller/          # REST контроллеры
│   │   └── AuthController.java      # Endpoint'ы аутентификации
│   ├── filter/              # Фильтры Gateway
│   │   ├── JwtAuthenticationFilter.java   # Проверка JWT токенов
│   │   └── RateLimitingFilter.java        # Ограничение запросов
│   ├── model/               # Модели данных (DTO)
│   │   ├── AuthRequest.java
│   │   ├── AuthResponse.java
│   │   └── ErrorResponse.java
│   ├── util/                # Утилиты
│   │   └── JwtUtil.java              # Работа с JWT токенами
│   ├── exception/           # Обработка ошибок
│   │   └── GlobalExceptionHandler.java
│   └── GatewayApplication.java       # Главный класс
└── src/main/resources/
    └── application.yml      # Конфигурация приложения
```

## Предварительные требования

1. **Java 21** установлена
2. **Maven** установлен
3. **Redis** установлен и запущен

### Установка Redis

**macOS:**
```bash
brew install redis
brew services start redis
```

**Linux (Ubuntu/Debian):**
```bash
sudo apt-get install redis-server
sudo systemctl start redis
```

**Windows:**
Скачайте с https://github.com/microsoftarchive/redis/releases

**Проверка Redis:**
```bash
redis-cli ping
# Должно вернуть: PONG
```

## Запуск приложения

1. **Клонировать проект:**
```bash
git clone https://github.com/TemirlanZheenaliev/atestasia-gateaway.git
cd atestasia-gateaway
```

2. **Убедиться что Redis запущен:**
```bash
redis-cli ping
```

3. **Запустить приложение:**

Через Maven:
```bash
mvn spring-boot:run
```

Или через IntelliJ IDEA:
- Открыть `GatewayApplication.java`
- Нажать зеленую кнопку Run

4. **Проверить что приложение запустилось:**
```bash
curl http://localhost:8090/actuator/health
```

## Использование API

### 1. Регистрация пользователя

```bash
curl -X POST http://localhost:8090/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "password123"
  }'
```

**Ответ:**
```
User registered successfully. Please login.
```

### 2. Вход (получение JWT токена)

```bash
curl -X POST http://localhost:8090/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "password123"
  }'
```

**Ответ:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "username": "testuser",
  "message": "Login successful",
  "expiresIn": 3600000
}
```

### 3. Проверка токена

```bash
curl -X GET http://localhost:8090/auth/validate \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

### 4. Запрос к защищенному endpoint'у

```bash
# Без токена - вернет 401 Unauthorized
curl http://localhost:8090/api/users/123

# С токеном - пропустит дальше
curl http://localhost:8090/api/users/123 \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

### 5. Тестирование Rate Limiting

Отправьте больше 10 запросов в минуту:

```bash
for i in {1..15}; do
  curl -X POST http://localhost:8090/auth/login \
    -H "Content-Type: application/json" \
    -d '{"username":"test","password":"test"}'
  echo ""
done
```

После 10-го запроса получите: `429 Too Many Requests`

## Архитектура

### Порядок обработки запроса:

```
1. Клиент отправляет запрос
   ↓
2. RateLimitingFilter (проверка лимита запросов)
   ↓
3. JwtAuthenticationFilter (проверка JWT токена)
   ↓
4. Security фильтры Spring Security
   ↓
5. Gateway маршрутизирует к нужному сервису
   ↓
6. Целевой микросервис обрабатывает запрос
```

### Компоненты:

**Фильтры (Filters):**
- `RateLimitingFilter` - ограничивает количество запросов с одного IP (10 в минуту)
- `JwtAuthenticationFilter` - проверяет JWT токен в заголовке Authorization

**Контроллеры (Controllers):**
- `AuthController` - предоставляет endpoint'ы для логина и регистрации

**Утилиты (Utils):**
- `JwtUtil` - создание, валидация и извлечение данных из JWT токенов

**Конфигурация (Config):**
- `SecurityConfig` - настройка Spring Security (отключение CSRF, разрешение открытых путей)
- `RedisConfig` - настройка реактивного Redis клиента

**Обработка ошибок:**
- `GlobalExceptionHandler` - централизованная обработка всех исключений

## Конфигурация

### application.yml - основные параметры:

```yaml
server:
  port: 8090              # Порт Gateway

jwt:
  secret: [Base64 строка] # Секрет для подписи JWT
  expiration: 3600000     # 1 час (в миллисекундах)

spring:
  data:
    redis:
      host: localhost     # Адрес Redis
      port: 6379          # Порт Redis

  cloud:
    gateway:
      routes:             # Маршруты к микросервисам
        - id: user-service
          uri: http://localhost:8081
          predicates:
            - Path=/api/users/**
```

### Изменение лимита запросов:

В файле `RateLimitingFilter.java`:
```java
private static final int MAX_REQUESTS_PER_MINUTE = 10; // Измените на нужное значение
```

### Изменение времени жизни токена:

В файле `application.yml`:
```yaml
jwt:
  expiration: 3600000  # В миллисекундах (1 час)
```

## Мониторинг

### Actuator Endpoints:

- **Health:** http://localhost:8090/actuator/health
- **Gateway Routes:** http://localhost:8090/actuator/gateway/routes
- **Metrics:** http://localhost:8090/actuator/metrics

### Проверка маршрутов:

```bash
curl http://localhost:8090/actuator/gateway/routes | jq
```

## Тестирование в Postman

1. Импортируйте collection с примерами запросов
2. Создайте переменную `token` для хранения JWT
3. Используйте `{{token}}` в заголовке Authorization

## Безопасность в продакшене

⚠️ **ВАЖНО для продакшена:**

1. **Изменить JWT секрет:**
   ```bash
   # Сгенерировать новый секрет
   echo -n "ваш-супер-секретный-ключ" | base64
   ```

2. **Использовать переменные окружения:**
   ```yaml
   jwt:
     secret: ${JWT_SECRET}
     expiration: ${JWT_EXPIRATION:3600000}
   ```

3. **Добавить реальную базу данных для пользователей**
   (сейчас используется простая проверка)

4. **Настроить CORS для конкретных доменов:**
   ```yaml
   allowedOrigins: "https://your-domain.com"
   ```

5. **Защитить Actuator endpoints:**
   ```yaml
   management:
     endpoints:
       web:
         exposure:
           include: health  # Только health в продакшене
   ```

6. **Использовать HTTPS** (не HTTP!)

7. **Добавить Redis пароль:**
   ```yaml
   spring:
     data:
       redis:
         password: ${REDIS_PASSWORD}
   ```

## Разработка

### Добавление нового маршрута:

В `application.yml`:
```yaml
- id: new-service
  uri: http://localhost:8084
  predicates:
    - Path=/api/new/**
  filters:
    - StripPrefix=2
```

### Добавление нового endpoint'а:

Создайте метод в контроллере:
```java
@GetMapping("/test")
public ResponseEntity<?> test() {
    return ResponseEntity.ok("Test successful");
}
```

## Troubleshooting

### Redis connection refused:
```bash
# Проверьте запущен ли Redis
redis-cli ping

# Запустите Redis если остановлен
brew services start redis  # macOS
sudo systemctl start redis # Linux
```

### JWT ошибки:
- Проверьте формат заголовка: `Bearer <token>`
- Проверьте что токен не истек (1 час по умолчанию)

### 429 Too Many Requests:
- Подождите 1 минуту
- Или увеличьте `MAX_REQUESTS_PER_MINUTE`

## Обучающие комментарии

В коде есть подробные комментарии на русском языке, объясняющие:
- Что делает каждая строка
- Зачем нужна каждая аннотация
- Как работают Java концепции
- Лучшие практики и паттерны

Идеально для изучения Java и Spring!

## Документация

- **ОБЪЯСНЕНИЕ_ПРОЕКТА.md** - Подробное объяснение проекта с примерами
- **ШПАРГАЛКА_ДЛЯ_АТТЕСТАЦИИ.md** - Краткая шпаргалка для аттестации

## Лицензия

MIT License

## Автор

Разработано с помощью Claude Code для обучения Java и Spring Boot.
