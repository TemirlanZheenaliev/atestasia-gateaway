# Быстрый старт - API Gateway

Минимальная инструкция для быстрого запуска и тестирования Gateway.

## 1. Установка Redis (если не установлен)

**macOS:**
```bash
brew install redis
brew services start redis
```

**Linux:**
```bash
sudo apt-get install redis-server
sudo systemctl start redis
```

**Проверка:**
```bash
redis-cli ping
# Должно вернуть: PONG
```

## 2. Запуск Gateway

**Через Maven:**
```bash
cd /Users/kanietamangeldiev/IdeaProjects/untitled
mvn clean install
mvn spring-boot:run
```

**Через IntelliJ IDEA:**
1. Открыть проект
2. Найти `GatewayApplication.java`
3. Нажать ▶️ (Run)

**Проверка запуска:**
```bash
curl http://localhost:8080/actuator/health
```

Должно вернуть:
```json
{"status":"UP"}
```

## 3. Быстрый тест - 5 минут

### Шаг 1: Логин (получение токена)

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"john","password":"secret123"}'
```

Ответ:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "username": "john",
  "message": "Login successful",
  "expiresIn": 3600000
}
```

**Скопируйте токен из ответа!**

### Шаг 2: Запрос БЕЗ токена (должна быть ошибка)

```bash
curl -i http://localhost:8080/api/users/123
```

Ожидается: `HTTP/1.1 401 Unauthorized`

### Шаг 3: Запрос С токеном (должен пропустить)

**Замените YOUR_TOKEN на свой токен!**

```bash
curl -i http://localhost:8080/api/users/123 \
  -H "Authorization: Bearer YOUR_TOKEN"
```

Ожидается: `503 Service Unavailable` (это нормально - сервис не запущен, но токен прошел проверку!)

### Шаг 4: Тест Rate Limiting

```bash
# Отправить 15 запросов быстро
for i in {1..15}; do
  curl -w " - HTTP %{http_code}\n" \
    -X POST http://localhost:8080/auth/login \
    -H "Content-Type: application/json" \
    -d '{"username":"test","password":"test"}'
done
```

Первые 10 запросов: `HTTP 200` или `HTTP 500`
Запросы 11-15: `HTTP 429` ⚠️ Too Many Requests

**✅ Если все 4 шага работают - Gateway настроен правильно!**

## 4. Сохранение токена для многократного использования

**В bash/zsh:**
```bash
# Получить и сохранить токен в переменную
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"john","password":"pass"}' \
  | grep -o '"token":"[^"]*' \
  | cut -d'"' -f4)

echo "Токен сохранен: $TOKEN"

# Использовать токен
curl http://localhost:8080/api/users/123 \
  -H "Authorization: Bearer $TOKEN"
```

**С jq (если установлен):**
```bash
# Установить jq (если нет)
brew install jq  # macOS
sudo apt-get install jq  # Linux

# Получить токен
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"john","password":"pass"}' \
  | jq -r '.token')

# Использовать
curl http://localhost:8080/api/users/123 \
  -H "Authorization: Bearer $TOKEN"
```

## 5. Проверка маршрутов Gateway

```bash
# Посмотреть все настроенные маршруты
curl http://localhost:8080/actuator/gateway/routes | jq
```

Вы увидите:
```json
[
  {
    "route_id": "user-service",
    "uri": "http://localhost:8081",
    "predicates": ["/api/users/**"],
    "filters": ["StripPrefix=2"]
  },
  {
    "route_id": "product-service",
    "uri": "http://localhost:8082",
    "predicates": ["/api/products/**"],
    "filters": ["StripPrefix=2"]
  }
]
```

## 6. Мониторинг Redis

**Подключиться к Redis CLI:**
```bash
redis-cli
```

**Команды для мониторинга:**
```redis
# Посмотреть все ключи rate limit
KEYS rate_limit:*

# Посмотреть счетчик для своего IP
GET rate_limit:127.0.0.1

# Посмотреть оставшееся время жизни (в секундах)
TTL rate_limit:127.0.0.1

# Мониторинг всех команд в реальном времени
MONITOR

# Выход
EXIT
```

## 7. Тестирование в Postman

### Импорт в Postman

1. Откройте Postman
2. Создайте новую коллекцию "Gateway"
3. Добавьте переменную `baseUrl`: `http://localhost:8080`

### Запросы

**1. Login:**
```
POST {{baseUrl}}/auth/login
Headers:
  Content-Type: application/json
Body (raw JSON):
{
  "username": "john",
  "password": "secret123"
}

Tests (Scripts):
pm.test("Login successful", function () {
    pm.response.to.have.status(200);
    var jsonData = pm.response.json();
    pm.collectionVariables.set("token", jsonData.token);
});
```

**2. Protected Endpoint:**
```
GET {{baseUrl}}/api/users/123
Headers:
  Authorization: Bearer {{token}}
```

**3. Validate Token:**
```
GET {{baseUrl}}/auth/validate
Headers:
  Authorization: Bearer {{token}}
```

## 8. Отладка (Troubleshooting)

### Gateway не запускается

**Порт 8080 занят:**
```bash
# Найти процесс
lsof -i :8080

# Убить процесс
kill -9 <PID>

# Или изменить порт в application.yml
server:
  port: 8081  # Другой порт
```

### Redis connection refused

```bash
# Проверить статус Redis
brew services list | grep redis  # macOS
sudo systemctl status redis      # Linux

# Запустить Redis
brew services start redis        # macOS
sudo systemctl start redis       # Linux
```

### JWT ошибка "Malformed JWT"

- Проверьте что токен начинается с `Bearer `
- Убедитесь что токен полностью скопирован (3 части через точку)
- Попробуйте получить новый токен

### 429 Too Many Requests не уходит

```bash
# Удалить ключ из Redis вручную
redis-cli DEL rate_limit:127.0.0.1

# Или подождать 60 секунд
sleep 60
```

## 9. Полезные команды

### Посмотреть логи в реальном времени

```bash
# При запуске через Maven
mvn spring-boot:run | grep -E "DEBUG|ERROR"

# Если запущено в фоне, найти PID
ps aux | grep GatewayApplication

# Посмотреть логи через journalctl (Linux)
journalctl -u gateway -f
```

### Тест производительности

```bash
# Установить Apache Bench (если нет)
brew install httpd  # macOS
sudo apt-get install apache2-utils  # Linux

# Нагрузочный тест (1000 запросов, 100 одновременных)
ab -n 1000 -c 100 \
  -H "Authorization: Bearer YOUR_TOKEN" \
  http://localhost:8080/api/users/123
```

### Очистка Redis

```bash
# Удалить все ключи rate limit
redis-cli --scan --pattern "rate_limit:*" | xargs redis-cli DEL

# Или очистить всю базу (ОСТОРОЖНО!)
redis-cli FLUSHDB
```

## 10. Следующие шаги

После успешного запуска:

1. **Настроить маршруты** под свои микросервисы в `application.yml`
2. **Добавить базу данных** для хранения пользователей
3. **Реализовать регистрацию** с сохранением в БД
4. **Настроить логирование** в файлы (logback.xml)
5. **Добавить метрики** (Prometheus, Grafana)
6. **Написать тесты** (JUnit, MockMvc)
7. **Dockerize** приложение (Dockerfile)

Подробнее см. файлы:
- `README.md` - полная документация
- `TESTING_GUIDE.md` - детальное тестирование
- `ARCHITECTURE.md` - архитектура системы

## 11. Cheat Sheet - Основные команды

```bash
# Запуск
mvn spring-boot:run

# Логин
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"user","password":"pass"}'

# Запрос с токеном
curl http://localhost:8080/api/users/123 \
  -H "Authorization: Bearer TOKEN"

# Health check
curl http://localhost:8080/actuator/health

# Маршруты
curl http://localhost:8080/actuator/gateway/routes | jq

# Redis ping
redis-cli ping

# Redis счетчик
redis-cli GET rate_limit:127.0.0.1

# Очистка rate limit
redis-cli DEL rate_limit:127.0.0.1

# Остановка
# Ctrl+C (если в терминале)
# или найти и убить процесс:
ps aux | grep GatewayApplication
kill <PID>
```

## 12. Горячие клавиши IntelliJ IDEA

- `⇧⇧` (Shift+Shift) - Поиск везде
- `⌘O` (Cmd+O) - Поиск класса
- `⌘⇧O` (Cmd+Shift+O) - Поиск файла
- `⌃R` (Ctrl+R) - Запуск приложения
- `⌃D` (Ctrl+D) - Отладка
- `⌘F9` (Cmd+F9) - Пересборка
- `⌘,` (Cmd+,) - Настройки

---

**Готово! Gateway запущен и работает! 🚀**

Если нужна помощь - смотрите:
- Полную документацию в `README.md`
- Примеры тестов в `TESTING_GUIDE.md`
- Объяснение архитектуры в `ARCHITECTURE.md`

Все файлы содержат подробные комментарии на русском языке для изучения Java!
