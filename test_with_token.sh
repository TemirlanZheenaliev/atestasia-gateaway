#!/bin/bash
# Тест с токеном

# Получаем токен
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"myuser","password":"mypassword"}' \
  | python3 -c "import sys, json; print(json.load(sys.stdin)['token'])")

echo "Полученный токен: $TOKEN"
echo ""
echo "Валидация токена:"
curl -X GET http://localhost:8080/auth/validate \
  -H "Authorization: Bearer $TOKEN"
echo ""
