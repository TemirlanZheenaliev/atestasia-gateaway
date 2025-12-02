# Инструкция по тестированию API Gateway

## Запуск приложения

1. **Убедитесь что Redis запущен:**
```bash
redis-cli ping
# Должно вернуть: PONG
```

Если Redis не запущен:
```bash
brew services start redis
```

2. **Запустите приложение:**
```bash
mvn spring-boot:run
```

Приложение запустится на порту **8080**.

---

## Способы тестирования

### 1️⃣ Через curl (терминал)

#### Проверка здоровья приложения
```bash
curl http://localhost:8080/actuator/health
```

Ожидаемый ответ: `"status":"UP"` и `"redis":{"status":"UP"}`

#### Логин (получение JWT токена)
```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"password123"}'
```

Ответ:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "username": "testuser",
  "message": "Login successful",
  "expiresIn": 3600000
}
```

#### Валидация токена
```bash
# Замените YOUR_TOKEN на токен из предыдущего запроса
curl -X GET http://localhost:8080/auth/validate \
  -H "Authorization: Bearer YOUR_TOKEN"
```

Ответ: `Token is valid for user: testuser`

#### Попытка доступа без токена
```bash
curl -X GET http://localhost:8080/auth/validate
```

Ответ: `Invalid authorization header` (это ожидаемое поведение)

---

### 2️⃣ Готовые скрипты

В корне проекта есть готовые скрипты:

#### Тест логина
```bash
./test_login.sh
```

#### Тест с токеном
```bash
./test_with_token.sh
```

#### Тест Rate Limiting
```bash
./test_rate_limit.sh
```

После 10-го запроса вы должны увидеть HTTP 429 (Too Many Requests).

---

### 3️⃣ Через Postman или Insomnia

#### Коллекция запросов:

**1. Health Check**
- Method: `GET`
- URL: `http://localhost:8080/actuator/health`

**2. Login**
- Method: `POST`
- URL: `http://localhost:8080/auth/login`
- Headers: `Content-Type: application/json`
- Body (JSON):
```json
{
  "username": "testuser",
  "password": "password123"
}
```

**3. Validate Token**
- Method: `GET`
- URL: `http://localhost:8080/auth/validate`
- Headers: `Authorization: Bearer YOUR_TOKEN_HERE`

---

### 4️⃣ Проверка Redis

#### Проверить что данные сохраняются в Redis:

```bash
# Подключиться к Redis CLI
redis-cli

# Посмотреть все ключи
KEYS *

# Посмотреть значение конкретного ключа
GET rate_limit:127.0.0.1

# Выход
exit
```

После отправки запросов вы увидите ключи вида `rate_limit:127.0.0.1` с количеством запросов.

---

### 5️⃣ Проверка маршрутов Gateway

```bash
curl http://localhost:8080/actuator/gateway/routes
```

Покажет настроенные маршруты (users, products, orders).

---

## Тест сценариев

### Сценарий 1: Нормальная работа
1. Получить токен через `/auth/login`
2. Использовать токен для `/auth/validate`
3. Проверить что валидация прошла успешно

### Сценарий 2: Rate Limiting
1. Отправить 15 запросов на `/auth/login` подряд
2. После 10-го запроса должен сработать лимит (HTTP 429)
3. Подождать 60 секунд
4. Попробовать снова - должно работать

### Сценарий 3: Неверный токен
1. Отправить запрос на `/auth/validate` с неверным токеном
2. Должна вернуться ошибка валидации

### Сценарий 4: Истекший токен
1. Подождать более 1 часа (или измените настройку в application.yml)
2. Токен должен стать недействительным

---

## Проверка логов

Смотреть логи приложения в реальном времени:
```bash
# Логи находятся в консоли где запущено mvn spring-boot:run
```

В логах вы увидите:
- Запросы к Gateway
- Работу фильтров (Rate Limiting, JWT)
- Обращения к Redis

---

## Мониторинг

### Actuator Endpoints:
- Health: `http://localhost:8080/actuator/health`
- Gateway Routes: `http://localhost:8080/actuator/gateway/routes`
- Metrics: `http://localhost:8080/actuator/metrics`

### Проверка всех endpoints:
```bash
curl http://localhost:8080/actuator | python3 -m json.tool
```

---

## Troubleshooting

### Приложение не запускается
1. Проверьте что Redis запущен: `redis-cli ping`
2. Проверьте что порт 8080 свободен: `lsof -i :8080`
3. Посмотрите логи ошибок в консоли

### Redis connection refused
```bash
# Запустите Redis
brew services start redis

# Проверьте
redis-cli ping
```

### 429 Too Many Requests появляется сразу
Redis может хранить старые счетчики. Очистите:
```bash
redis-cli FLUSHALL
```

### JWT ошибки
- Проверьте формат заголовка: `Authorization: Bearer <token>`
- Убедитесь что токен не истек (время жизни 1 час)
- Проверьте что токен скопирован полностью без пробелов

---

## Дополнительные команды

### Остановить приложение
В терминале где запущен `mvn spring-boot:run`, нажмите `Ctrl+C`

### Пересобрать проект
```bash
mvn clean install
```

### Запустить в фоне
```bash
nohup mvn spring-boot:run > app.log 2>&1 &
```

### Остановить фоновый процесс
```bash
# Найти процесс
lsof -i :8080

# Убить процесс
kill -9 <PID>
```

---

## Результаты успешного теста

✅ Health endpoint возвращает status UP
✅ Redis status UP
✅ Login возвращает JWT токен
✅ Token validation работает
✅ Rate limiting срабатывает после 10 запросов
✅ Неверные токены отклоняются

Если все пункты работают - ваш Gateway настроен правильно! 🎉
