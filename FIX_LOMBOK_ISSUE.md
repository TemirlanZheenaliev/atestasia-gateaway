# Инструкция по исправлению ошибки "Cannot resolve symbol 'Value'"

## Проблема
IntelliJ IDEA не распознает аннотации Lombok (@Value, @Builder, @Data и т.д.) из-за несовместимости Lombok edge-SNAPSHOT с Java 25.

## Решение

### Шаг 1: Установить Java 21 для проекта в IDEA

1. Откройте **File → Project Structure** (или нажмите `⌘ ;` на Mac)
2. В разделе **Project** убедитесь, что:
   - **SDK**: `21 (Java version 21.0.9)` или выше
   - **Language level**: `21 - Sealed types, always-strict floating-point semantics`
3. Нажмите **OK**

### Шаг 2: Обновить настройки Maven в IDEA

1. Откройте правую панель **Maven** (или View → Tool Windows → Maven)
2. Нажмите иконку **Reload All Maven Projects** (🔄)
3. Дождитесь завершения загрузки зависимостей

### Шаг 3: Включить Annotation Processing (если еще не включено)

1. Откройте **Settings/Preferences** (`⌘ ,` на Mac или `Ctrl+Alt+S` на Windows/Linux)
2. Перейдите в **Build, Execution, Deployment → Compiler → Annotation Processors**
3. Убедитесь, что:
   - ✅ **Enable annotation processing** включено
   - ✅ **Obtain processors from project classpath** выбрано
4. Нажмите **OK**

### Шаг 4: Установить/Обновить Lombok плагин

1. Откройте **Settings/Preferences** → **Plugins**
2. В поиске введите "Lombok"
3. Установите/Обновите плагин **Lombok** (если не установлен)
4. Перезапустите IDEA если потребуется

### Шаг 5: Очистить кэш и пересобрать проект

1. Выполните **File → Invalidate Caches...** → **Invalidate and Restart**
2. После перезапуска IDEA выполните:
   - **Build → Rebuild Project**

### Шаг 6: Установить Java 21 как основную версию (опционально)

Если хотите использовать Java 21 по умолчанию в терминале, добавьте в `~/.zshrc` или `~/.bash_profile`:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
```

Затем перезапустите терминал или выполните:
```bash
source ~/.zshrc  # или source ~/.bash_profile
```

## Проверка

После выполнения всех шагов:

1. Откройте файл `AuthController.java`
2. Убедитесь, что импорт `import org.springframework.beans.annotation.Value;` больше не подчеркнут красным
3. Все аннотации Lombok (@Builder, @Data, @Value) должны работать корректно

## Что было исправлено в коде

- ✅ Обновлена версия Lombok: `edge-SNAPSHOT` → `1.18.36`
- ✅ Исправлена конфигурация компилятора в `pom.xml`
- ✅ Обновлен файл `.idea/compiler.xml` с правильным путем к Lombok
- ✅ Проект успешно собирается с Java 21

## Сборка через командную строку

Проект успешно собирается через Maven:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
mvn clean compile
```

Результат: **BUILD SUCCESS** ✅

---

**Важно**: IntelliJ IDEA должен использовать Java 21 для проекта, а не Java 25, так как Lombok 1.18.36 не полностью поддерживает Java 25.
