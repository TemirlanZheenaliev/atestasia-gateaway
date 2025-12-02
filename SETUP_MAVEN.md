# Настройка Maven для проекта

## 🎯 У тебя есть 2 варианта:

### ✅ Вариант 1: Использовать встроенный Maven IntelliJ IDEA (ПРОЩЕ)

IntelliJ IDEA уже имеет встроенный Maven! Просто нужно правильно настроить проект.

**Шаги:**

#### 1. Открыть Maven панель в IntelliJ IDEA

Справа на панели инструментов найди вкладку **Maven** (иконка с буквой M).

Если не видишь:
- **View → Tool Windows → Maven**

#### 2. Настроить Maven в проекте

Правый клик на файл **`pom.xml`** (в корне проекта) → **Add as Maven Project**

#### 3. Загрузить зависимости

В Maven панели справа:
- Нажми иконку 🔄 **Reload All Maven Projects** (первая иконка сверху)

Начнется загрузка:
```
Downloading: org.springframework.boot:spring-boot-starter-parent:3.2.1
Downloading: org.springframework.cloud:spring-cloud-dependencies:2023.0.0
Downloading: io.jsonwebtoken:jjwt-api:0.12.3
...
```

Подожди 2-5 минут. Внизу экрана будет показан прогресс.

#### 4. Проверка

После загрузки в Maven панели должны появиться:
- **Lifecycle** (clean, compile, test, package, install)
- **Plugins**
- **Dependencies** (список всех библиотек)

#### 5. Пересборка проекта

**Build → Rebuild Project**

✅ **Готово! Ошибки должны исчезнуть!**

---

### ✅ Вариант 2: Установить Maven через Homebrew

Если хочешь использовать Maven из командной строки (для скриптов, CI/CD).

#### Шаг 1: Установить Homebrew (если еще нет)

```bash
/bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"
```

**Важно после установки!** Homebrew покажет команды для добавления в PATH. Выполни их!

Обычно это:
```bash
echo 'eval "$(/opt/homebrew/bin/brew shellenv)"' >> ~/.zprofile
eval "$(/opt/homebrew/bin/brew shellenv)"
```

#### Шаг 2: Установить Maven

```bash
brew install maven
```

#### Шаг 3: Проверить установку

```bash
mvn --version
```

Должно вывести:
```
Apache Maven 3.9.x
Maven home: /opt/homebrew/Cellar/maven/3.9.x
Java version: 21.0.x, vendor: Oracle Corporation
```

#### Шаг 4: Загрузить зависимости проекта

```bash
cd /Users/kanietamangeldiev/IdeaProjects/untitled
mvn clean install
```

Это скачает все библиотеки и скомпилирует проект.

---

## 🔧 Настройка Maven в IntelliJ IDEA Settings

Если установил Maven через Homebrew, можно настроить IntelliJ использовать его:

1. **IntelliJ IDEA → Settings** (Cmd + ,)
2. **Build, Execution, Deployment → Build Tools → Maven**
3. **Maven home path**:
   - Если установил через Homebrew: `/opt/homebrew/Cellar/maven/3.9.x/libexec`
   - Или используй встроенный: `Bundled (Maven 3)`

**Рекомендация:** Оставь **Bundled (Maven 3)** - это проще.

---

## 🚀 Быстрый старт (рекомендуемый путь)

### Вот что нужно сделать ПРЯМО СЕЙЧАС:

#### 1. В IntelliJ IDEA справа открой панель **Maven**

Если не видишь - **View → Tool Windows → Maven**

#### 2. Правый клик на `pom.xml` → **Add as Maven Project**

#### 3. В Maven панели нажми 🔄 **Reload All Maven Projects**

#### 4. Подожди 2-5 минут пока загрузятся библиотеки

Внизу увидишь прогресс:
```
Resolving Maven dependencies...
Downloading: https://repo.maven.apache.org/...
```

#### 5. После завершения: **Build → Rebuild Project**

#### 6. Включить Annotation Processing для Lombok

**Settings → Build → Compiler → Annotation Processors**
- ✅ Enable annotation processing

#### 7. Установить Lombok Plugin

**Settings → Plugins → Marketplace**
- Найти "Lombok"
- Install
- Restart IDE

---

## ✅ Проверка что все работает

### Тест 1: Maven панель

В Maven панели справа должны быть:
```
gateway
├── Lifecycle
│   ├── clean
│   ├── validate
│   ├── compile
│   ├── test
│   ├── package
│   └── install
├── Plugins
└── Dependencies
    ├── org.springframework.boot:spring-boot-starter-web:3.2.1
    ├── org.springframework.cloud:spring-cloud-starter-gateway:2023.0.0
    ├── io.jsonwebtoken:jjwt-api:0.12.3
    └── ...
```

### Тест 2: External Libraries

В Project панели слева разверни **External Libraries**.

Должны быть:
- ✅ Maven: org.springframework.boot:spring-boot-starter-xxx
- ✅ Maven: io.jsonwebtoken:jjwt-xxx
- ✅ Maven: org.projectlombok:lombok

### Тест 3: Код без ошибок

Открой `GatewayApplication.java`:

```java
@SpringBootApplication  // ← Не должно быть красным!
public class GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
```

Если `@SpringBootApplication` **зеленый** - всё OK! ✅

---

## 🐛 Проблемы и решения

### Проблема: "Cannot resolve symbol SpringBootApplication"

**Причина:** Maven зависимости не загрузились.

**Решение:**
1. Maven панель → 🔄 Reload All Maven Projects
2. Подожди завершения
3. Build → Rebuild Project

---

### Проблема: Maven панель пустая

**Причина:** pom.xml не распознан как Maven проект.

**Решение:**
1. Правый клик на `pom.xml`
2. **Add as Maven Project**
3. 🔄 Reload

---

### Проблема: "Project JDK is not defined"

**Причина:** Java SDK не настроена.

**Решение:**
1. File → Project Structure (Cmd + ;)
2. Project → SDK → Add SDK → Download JDK
3. Version: 21, Vendor: Oracle OpenJDK
4. Download

---

### Проблема: Lombok не работает (@Data, @Builder не генерируют код)

**Причина:** Annotation Processing выключен или Lombok plugin нет.

**Решение:**
1. Settings → Build → Compiler → Annotation Processors
   - ✅ Enable annotation processing
2. Settings → Plugins → Lombok → Install
3. Restart IntelliJ IDEA

---

## 📊 Что происходит при загрузке Maven зависимостей?

Maven скачивает библиотеки в папку:
```
~/.m2/repository/
```

Например:
```
~/.m2/repository/org/springframework/boot/spring-boot-starter-web/3.2.1/
~/.m2/repository/io/jsonwebtoken/jjwt-api/0.12.3/
~/.m2/repository/org/projectlombok/lombok/1.18.30/
```

Всего скачается около **150-200 MB** библиотек.

IntelliJ IDEA потом использует эти библиотеки для:
- Автодополнения кода
- Проверки ошибок
- Компиляции
- Запуска приложения

---

## 🎯 Итоговый чеклист

Выполни по порядку:

- [ ] Открыть Maven панель справа (View → Tool Windows → Maven)
- [ ] Правый клик на pom.xml → Add as Maven Project
- [ ] Нажать 🔄 Reload All Maven Projects
- [ ] Подождать 2-5 минут (загрузка библиотек)
- [ ] Settings → Compiler → Annotation Processors → ✅ Enable
- [ ] Settings → Plugins → Lombok → Install → Restart
- [ ] Build → Rebuild Project
- [ ] Проверить что ошибок нет (GatewayApplication.java)
- [ ] Попробовать запустить (зеленая ▶️)

---

## 🚀 После настройки

Когда все заработает:

1. **Установи Redis:**
   ```bash
   brew install redis
   brew services start redis
   redis-cli ping  # Должно: PONG
   ```

2. **Запусти приложение:**
   - Открой `GatewayApplication.java`
   - Нажми зеленую ▶️

3. **Протестируй:**
   ```bash
   curl http://localhost:8080/actuator/health
   ```

4. **Изучай код!** Все файлы имеют подробные комментарии.

---

## 💡 Совет

**Maven не обязательно устанавливать отдельно!**

IntelliJ IDEA имеет встроенный Maven (Bundled Maven 3).

Используй встроенный - это проще и работает из коробки.

---

**Удачи с настройкой! 🚀**

Следующий шаг: **START_HERE.md** → Шаг 2 (установить Redis)
