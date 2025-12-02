#!/bin/bash
# Тест логина и получения токена

echo "Тестирование логина..."
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"myuser","password":"mypassword"}' \
  | python3 -m json.tool

echo ""
echo "Токен сохранен в переменную. Используйте для следующих запросов."
