#!/bin/bash
# Тест Rate Limiting - отправляет 15 запросов

echo "Отправка 15 запросов для проверки Rate Limiting (лимит: 10 запросов/минуту)..."
echo ""

for i in {1..15}; do
  RESPONSE=$(curl -s -w "\nHTTP_CODE:%{http_code}" \
    -X POST http://localhost:8080/auth/login \
    -H "Content-Type: application/json" \
    -d "{\"username\":\"ratelimit\",\"password\":\"test\"}")
  
  HTTP_CODE=$(echo "$RESPONSE" | grep "HTTP_CODE" | cut -d: -f2)
  
  if [ "$HTTP_CODE" = "429" ]; then
    echo "Запрос #$i: ❌ HTTP 429 - Too Many Requests (Rate limit сработал!)"
  else
    echo "Запрос #$i: ✅ HTTP $HTTP_CODE - OK"
  fi
  
  sleep 0.1
done

echo ""
echo "Подождите 60 секунд для сброса лимита, затем попробуйте снова."
