# Руководство по тестированию API Gateway

Этот документ содержит пошаговые инструкции для тестирования всех функций Gateway.

## Подготовка

### 1. Запустите Redis

```bash
# macOS
brew services start redis

# Linux
sudo systemctl start redis

# Проверка
redis-cli ping
# Должно вернуть: PONG
```

### 2. Запустите Gateway

```bash
mvn spring-boot:run
```

Или через IntelliJ IDEA запустите `GatewayApplication.java`

### 3. Дождитесь запуска

Вы увидите в консоли:
```
Started GatewayApplication in X.XXX seconds
```

## Сценарии тестирования

### Сценарий 1: Регистрация и Логин

#### Шаг 1: Регистрация нового пользователя

**Запрос:**
```bash
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john",
    "password": "secret123"
  }'
```

**Ожидаемый результат:** HTTP 201
```
User registered successfully. Please login.
```

**Что происходит:**
1. Запрос попадает в `AuthController.register()`
2. Данные валидируются через `@Valid`
3. В реальном приложении пользователь сохранился бы в БД
4. Возвращается успешный ответ

---

#### Шаг 2: Вход (получение JWT токена)

**Запрос:**
```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john",
    "password": "secret123"
  }'
```

**Ожидаемый результат:** HTTP 200
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJqb2huIiwiaWF0IjoxNzA2MjgwMDAwLCJleHAiOjE3MDYyODM2MDB9.signature",
  "username": "john",
  "message": "Login successful",
  "expiresIn": 3600000
}
```

**Что происходит:**
1. Запрос попадает в `AuthController.login()`
2. `JwtUtil.generateToken()` создает JWT токен
3. Токен подписывается секретным ключом
4. Возвращается токен со временем истечения

**Сохраните токен!** Он понадобится для следующих запросов.

---

### Сценарий 2: Проверка JWT аутентификации

#### Шаг 3: Запрос БЕЗ токена (должен быть отклонен)

**Запрос:**
```bash
curl -v http://localhost:8080/api/users/123
```

**Ожидаемый результат:** HTTP 401 Unauthorized

**Что происходит:**
1. Запрос попадает в `RateLimitingFilter` (пропускает)
2. Запрос попадает в `JwtAuthenticationFilter`
3. Фильтр не находит заголовок `Authorization`
4. Возвращается 401 Unauthorized

---

#### Шаг 4: Запрос С токеном (должен быть пропущен)

**Замените `YOUR_TOKEN` на токен из Шага 2!**

```bash
curl -v http://localhost:8080/api/users/123 \
  -H "Authorization: Bearer YOUR_TOKEN"
```

**Ожидаемый результат:** HTTP 503 или ошибка подключения

Это НОРМАЛЬНО! Gateway пытается перенаправить запрос на `http://localhost:8081` (user-service), но он не запущен.

**Что происходит:**
1. `RateLimitingFilter` пропускает (счетчик в Redis)
2. `JwtAuthenticationFilter` проверяет токен
3. Токен валидный - запрос пропущен
4. Gateway пытается отправить на `localhost:8081`
5. Сервис не запущен - ошибка подключения

**Это доказывает что аутентификация работает!**

---

#### Шаг 5: Запрос с НЕВАЛИДНЫМ токеном

```bash
curl -v http://localhost:8080/api/users/123 \
  -H "Authorization: Bearer invalid.token.here"
```

**Ожидаемый результат:** HTTP 401 Unauthorized

**Что происходит:**
1. `JwtAuthenticationFilter` пытается распарсить токен
2. Токен невалидный - выбрасывается исключение
3. Возвращается 401 Unauthorized

---

### Сценарий 3: Проверка открытых endpoints

#### Шаг 6: Доступ к Actuator (БЕЗ токена)

```bash
curl http://localhost:8080/actuator/health
```

**Ожидаемый результат:** HTTP 200
```json
{
  "status": "UP",
  "components": {
    "redis": {
      "status": "UP",
      "details": {
        "version": "7.x.x"
      }
    }
  }
}
```

**Что происходит:**
1. `JwtAuthenticationFilter` проверяет путь `/actuator/health`
2. Путь в списке `OPEN_ENDPOINTS` - пропускает БЕЗ проверки токена
3. Spring Actuator возвращает статус здоровья

---

#### Шаг 7: Просмотр маршрутов Gateway

```bash
curl http://localhost:8080/actuator/gateway/routes | jq
```

**Ожидаемый результат:** JSON со всеми маршрутами
```json
[
  {
    "route_id": "user-service",
    "route_definition": {
      "id": "user-service",
      "predicates": [
        {
          "name": "Path",
          "args": {
            "pattern": "/api/users/**"
          }
        }
      ],
      "uri": "http://localhost:8081"
    }
  }
]
```

---

### Сценарий 4: Тестирование Rate Limiting

#### Шаг 8: Отправка множества запросов

**Скрипт для автоматической отправки 15 запросов:**

```bash
for i in {1..15}; do
  echo "Запрос $i:"
  curl -w "\nHTTP Code: %{http_code}\n" \
    -X POST http://localhost:8080/auth/login \
    -H "Content-Type: application/json" \
    -d '{"username":"test","password":"test"}'
  echo "---"
  sleep 0.5
done
```

**Ожидаемый результат:**
- Запросы 1-10: HTTP 200 или 500 (в зависимости от валидности данных)
- Запросы 11-15: HTTP 429 Too Many Requests

**Что происходит:**
1. `RateLimitingFilter` для каждого запроса:
   - Увеличивает счетчик в Redis: `INCR rate_limit:127.0.0.1`
   - Проверяет значение
2. Первый запрос: счетчик = 1, устанавливает TTL 60 секунд
3. 10-й запрос: счетчик = 10, пропускает
4. 11-й запрос: счетчик = 11 > 10, возвращает 429

---

#### Шаг 9: Проверка счетчика в Redis

**Во время отправки запросов откройте Redis CLI:**

```bash
redis-cli

# Посмотреть значение счетчика
GET rate_limit:127.0.0.1

# Посмотреть оставшееся время жизни ключа (в секундах)
TTL rate_limit:127.0.0.1

# Посмотреть все ключи rate limit
KEYS rate_limit:*
```

**Пример вывода:**
```
127.0.0.1:6379> GET rate_limit:127.0.0.1
"11"

127.0.0.1:6379> TTL rate_limit:127.0.0.1
(integer) 45
```

---

#### Шаг 10: Ожидание сброса лимита

**Подождите 60 секунд и повторите запрос:**

```bash
sleep 60
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"test","password":"test"}'
```

**Ожидаемый результат:** HTTP 200 (лимит сброшен)

**Что происходит:**
1. Redis автоматически удалил ключ после TTL 60 секунд
2. Новый запрос создает счетчик заново с значением 1
3. Запрос проходит

---

### Сценарий 5: Тестирование валидации

#### Шаг 11: Отправка ПУСТОГО username

```bash
curl -v -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "",
    "password": "test123"
  }'
```

**Ожидаемый результат:** HTTP 400 Bad Request
```json
{
  "timestamp": "2025-01-26T10:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed: username: Username is required; ",
  "path": "login"
}
```

**Что происходит:**
1. `@Valid` в контроллере проверяет `AuthRequest`
2. Находит нарушение `@NotBlank` на поле `username`
3. Spring выбрасывает `WebExchangeBindException`
4. `GlobalExceptionHandler` ловит исключение
5. Возвращает красивый JSON с описанием ошибки

---

#### Шаг 12: Отправка без пароля

```bash
curl -v -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "test"
  }'
```

**Ожидаемый результат:** HTTP 400 Bad Request
```json
{
  "message": "Validation failed: password: Password is required; "
}
```

---

### Сценарий 6: Проверка истечения токена

#### Шаг 13: Изменение времени жизни токена (опционально)

Для быстрого теста измените в `application.yml`:
```yaml
jwt:
  expiration: 5000  # 5 секунд вместо 1 часа
```

Перезапустите приложение.

#### Шаг 14: Получите новый токен

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"test","password":"test"}' \
  | jq -r '.token')

echo "Token: $TOKEN"
```

#### Шаг 15: Используйте токен сразу (должен работать)

```bash
curl http://localhost:8080/api/users/123 \
  -H "Authorization: Bearer $TOKEN"
```

#### Шаг 16: Подождите 6 секунд и попробуйте снова

```bash
sleep 6

curl -v http://localhost:8080/api/users/123 \
  -H "Authorization: Bearer $TOKEN"
```

**Ожидаемый результат:** HTTP 401 Unauthorized

**Что происходит:**
1. `JwtUtil.extractExpiration()` получает дату истечения из токена
2. `isTokenExpired()` сравнивает с текущим временем
3. Токен просрочен - возвращается 401

---

## Анализ логов

При запуске с DEBUG уровнем вы увидите в логах:

**При успешной аутентификации:**
```
DEBUG c.t.gateway.filter.JwtAuthenticationFilter : Extracted username: john
DEBUG c.t.gateway.filter.JwtAuthenticationFilter : Token validation: PASSED
DEBUG o.s.c.g.handler.RoutePredicateHandlerMapping : Route matched: user-service
```

**При rate limiting:**
```
DEBUG c.t.gateway.filter.RateLimitingFilter : IP: 127.0.0.1, Count: 11
DEBUG c.t.gateway.filter.RateLimitingFilter : Rate limit exceeded
```

**При ошибке валидации:**
```
DEBUG c.t.g.exception.GlobalExceptionHandler : Validation failed for: username
```

---

## Проверка в Postman

### Создание Collection

1. Создайте новую коллекцию "Gateway Tests"

2. Добавьте переменную `baseUrl`: `http://localhost:8080`

3. Создайте запросы:

**Login (POST {{baseUrl}}/auth/login):**
```json
{
  "username": "test",
  "password": "password"
}
```

В Tests добавьте:
```javascript
pm.test("Status is 200", function () {
    pm.response.to.have.status(200);
});

pm.test("Token exists", function () {
    var jsonData = pm.response.json();
    pm.expect(jsonData.token).to.exist;
    pm.collectionVariables.set("token", jsonData.token);
});
```

**Protected Endpoint (GET {{baseUrl}}/api/users/123):**

Headers:
```
Authorization: Bearer {{token}}
```

---

## Troubleshooting

### Redis не запускается:
```bash
# Проверьте статус
brew services list | grep redis

# Посмотрите логи
tail -f /usr/local/var/log/redis.log
```

### Gateway не запускается:
```bash
# Проверьте порт 8080 не занят
lsof -i :8080

# Убейте процесс если занят
kill -9 <PID>
```

### JWT ошибки "Invalid signature":
- Проверьте что `jwt.secret` в Base64
- Убедитесь что секрет достаточно длинный (минимум 256 бит)

---

## Продвинутое тестирование

### Нагрузочное тестирование с Apache Bench

```bash
# 1000 запросов, 10 одновременных
ab -n 1000 -c 10 \
  -H "Authorization: Bearer YOUR_TOKEN" \
  http://localhost:8080/api/users/123
```

### Тестирование с curl и jq

```bash
# Красивый вывод JSON
curl -s http://localhost:8080/actuator/health | jq '.'

# Извлечение только токена
curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"test","password":"test"}' \
  | jq -r '.token'
```

---

## Итоговая проверка

Все работает правильно если:
- ✅ Регистрация возвращает 201
- ✅ Логин возвращает JWT токен
- ✅ Запрос без токена возвращает 401
- ✅ Запрос с токеном проходит аутентификацию
- ✅ После 10 запросов возвращается 429
- ✅ Валидация ловит пустые поля
- ✅ Actuator доступен без токена
- ✅ Redis хранит счетчики

**Поздравляю! Ваш API Gateway работает корректно! 🎉**
