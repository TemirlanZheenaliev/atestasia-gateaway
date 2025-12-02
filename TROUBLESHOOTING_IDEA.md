# Исправление ошибок в IntelliJ IDEA

## 🔴 Красные подчеркивания в коде - это НОРМАЛЬНО!

При первом открытии проекта ты увидишь много красных ошибок. **Не паникуй!** Это происходит потому что:

1. ✅ Maven еще не загрузил библиотеки (Spring Boot, JWT, Redis и т.д.)
2. ✅ IntelliJ IDEA индексирует проект
3. ✅ SDK может быть не настроен

## 📋 Пошаговое исправление

### Шаг 1: Проверить Java SDK

**В IntelliJ IDEA:**

1. Нажми `Cmd + ;` (или `File → Project Structure`)
2. Слева выбери **Project**
3. Проверь:
   - **SDK**: Должна быть **21** (или 17, но лучше 21)
   - **Language level**: **21 - Pattern matching for switch**

**Если Java 21 нет в списке:**

1. Нажми **Add SDK → Download JDK**
2. Выбери:
   - **Vendor**: Oracle OpenJDK или Amazon Corretto
   - **Version**: 21
3. Нажми **Download**
4. После загрузки выбери её

---

### Шаг 2: Настроить Maven

**Проверить что Maven настроен:**

1. Открой правую панель: **View → Tool Windows → Maven** (или нажми на вкладку справа)
2. Ты должен увидеть:
   ```
   gateway
   ├── Lifecycle
   │   ├── clean
   │   ├── validate
   │   ├── compile
   │   ├── test
   │   └── ...
   └── Dependencies
   ```

**Если Maven панели нет:**

1. Правый клик на файл `pom.xml`
2. Выбери **Add as Maven Project**

---

### Шаг 3: Загрузить зависимости Maven

**В Maven панели справа:**

1. Нажми **🔄 Reload All Maven Projects** (иконка справа вверху в Maven панели)
2. Дождись загрузки (может занять 2-5 минут)
3. Внизу экрана увидишь прогресс:
   ```
   Downloading: org.springframework.boot:spring-boot-starter-parent:3.2.1
   Downloading: org.springframework.cloud:spring-cloud-dependencies:2023.0.0
   ...
   ```

**Или через меню:**

1. Правый клик на `pom.xml`
2. **Maven → Reload Project**

---

### Шаг 4: Включить Annotation Processing (для Lombok)

Lombok генерирует код автоматически (@Data, @Builder), нужно включить обработку аннотаций:

1. `Cmd + ,` (Preferences/Settings)
2. Найди: **Build, Execution, Deployment → Compiler → Annotation Processors**
3. Включи галочку: ✅ **Enable annotation processing**
4. Нажми **Apply** и **OK**

---

### Шаг 5: Установить Lombok Plugin (если нет)

1. `Cmd + ,` (Preferences/Settings)
2. **Plugins**
3. Вкладка **Marketplace**
4. Найди: **Lombok**
5. Нажми **Install**
6. Перезапусти IntelliJ IDEA

---

### Шаг 6: Rebuild проекта

После всех настроек:

1. **Build → Rebuild Project**
2. Дождись завершения
3. Ошибки должны исчезнуть!

---

## ✅ Проверка что все работает

### Тест 1: Откройте любой класс

Например `GatewayApplication.java`:

```java
@SpringBootApplication  // ← Не должно быть красным!
public class GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
```

**Если `@SpringBootApplication` красный:**
- Maven зависимости еще не загружены
- Повторите Шаг 3

---

### Тест 2: Посмотрите External Libraries

1. В проекте слева найди **External Libraries**
2. Разверни
3. Должны быть библиотеки:
   - ✅ `Maven: org.springframework.boot:spring-boot-starter-xxx`
   - ✅ `Maven: io.jsonwebtoken:jjwt-xxx`
   - ✅ `Maven: org.projectlombok:lombok`

**Если их нет:**
- Maven не загрузил зависимости
- Повторите Шаг 3

---

### Тест 3: Запуск приложения

1. Откройте `GatewayApplication.java`
2. Справа от `public class` увидите зеленую ▶️
3. Нажмите **Run 'GatewayApplication'**

**Ошибки при запуске:**

#### "Cannot resolve symbol 'SpringApplication'"
→ Maven зависимости не загружены, повторите Шаг 3

#### "java: invalid source release: 21"
→ SDK настроен неправильно, повторите Шаг 1

#### "Redis connection refused"
→ Redis не запущен:
```bash
brew install redis
brew services start redis
redis-cli ping  # Должно вернуть PONG
```

---

## 🐛 Типичные ошибки и решения

### Ошибка: "Cannot resolve symbol" для всех классов Spring

**Причина:** Maven зависимости не загружены

**Решение:**
```
1. Maven панель справа → 🔄 Reload All Maven Projects
2. Дождаться загрузки (2-5 минут)
3. Build → Rebuild Project
```

---

### Ошибка: Lombok не работает (@Data не генерирует методы)

**Причина:** Annotation Processing выключен или Lombok plugin не установлен

**Решение:**
```
1. Settings → Build → Compiler → Annotation Processors
   ✅ Enable annotation processing
2. Settings → Plugins → Marketplace → Найти "Lombok" → Install
3. Перезапустить IntelliJ IDEA
```

---

### Ошибка: "java: error: release version 21 not found"

**Причина:** Java 21 SDK не настроена

**Решение:**
```
1. File → Project Structure (Cmd + ;)
2. Project → SDK → Add SDK → Download JDK
3. Version: 21, Vendor: Oracle OpenJDK
4. Download → Apply → OK
```

---

### Ошибка: "Cannot find bean of type ReactiveRedisTemplate"

**Причина:** Приложение не может создать Redis bean

**Проверьте:**
1. Redis запущен: `redis-cli ping`
2. В `application.yml` правильный host и port:
   ```yaml
   spring:
     data:
       redis:
         host: localhost
         port: 6379
   ```

---

### Ошибка: "Port 8080 already in use"

**Причина:** Порт 8080 занят другим приложением

**Решение 1 - Остановить процесс:**
```bash
lsof -i :8080
kill -9 <PID>
```

**Решение 2 - Изменить порт:**
В `application.yml`:
```yaml
server:
  port: 8081  # Другой порт
```

---

## 📊 Индикаторы что все работает

### ✅ В коде:
- Нет красных подчеркиваний
- Import'ы зеленые
- @Annotations работают
- Автодополнение (Ctrl+Space) предлагает методы

### ✅ В Maven панели:
- Видны Dependencies
- Lifecycle команды доступны
- Нет красных иконок ошибок

### ✅ При запуске:
```
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/
 :: Spring Boot ::                (v3.2.1)

2025-01-26T10:30:00.000+06:00  INFO 12345 --- [main] c.t.g.GatewayApplication: Starting GatewayApplication
2025-01-26T10:30:05.000+06:00  INFO 12345 --- [main] c.t.g.GatewayApplication: Started GatewayApplication in 5.123 seconds
```

---

## 🎯 Быстрый чеклист

Перед запуском проверьте:

- [ ] Java 21 SDK установлена и выбрана
- [ ] Maven зависимости загружены
- [ ] Annotation Processing включен
- [ ] Lombok plugin установлен
- [ ] Проект пересобран (Rebuild)
- [ ] Redis запущен
- [ ] Порт 8080 свободен

---

## 🆘 Если ничего не помогло

### Радикальное решение - Переоткрыть проект:

1. **File → Close Project**
2. Удалить кеш:
   ```bash
   rm -rf /Users/kanietamangeldiev/IdeaProjects/untitled/.idea
   rm -rf /Users/kanietamangeldiev/IdeaProjects/untitled/target
   ```
3. **File → Open → Выбрать папку проекта**
4. Дождаться индексации
5. Maven панель → 🔄 Reload All Maven Projects

### Полный сброс Maven:

```bash
cd /Users/kanietamangeldiev/IdeaProjects/untitled
rm -rf ~/.m2/repository/org/springframework
mvn clean install -U
```

### Invalide Caches (очистить кеш IDE):

1. **File → Invalidate Caches...**
2. Выбрать все галочки
3. **Invalidate and Restart**

---

## 📞 Логи и диагностика

### Посмотреть Maven логи:

В Maven панели:
- Нажмите любую задачу (например `clean`)
- Внизу откроется консоль с логами

### Посмотреть Build логи:

**View → Tool Windows → Build**

Здесь будут ошибки компиляции.

### Посмотреть Run логи:

**View → Tool Windows → Run**

Здесь логи запущенного приложения.

---

## ✨ После исправления

Когда все ошибки исчезнут:

1. 🚀 Запустите приложение (зеленая ▶️ возле GatewayApplication)
2. 🧪 Протестируйте API (см. QUICK_START.md)
3. 📚 Изучайте код с комментариями
4. 🎓 Экспериментируйте и учитесь!

---

**Удачи! Если возникнут вопросы - пиши! 💪**
