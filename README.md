# Food Bill Calculator

Android-приложение для разделения общего счета в ресторане: участники, блюда, порции, общие расходы, распознавание чека по фото (Tesseract 5 через Tesseract4Android, rus+eng) и экспорт отчета в PNG.

## Стек

Kotlin, Jetpack Compose (Material 3), Hilt, Room, Coroutines/Flow, Gradle convention plugins, version catalog.

## Модули

| Модуль | Назначение |
| --- | --- |
| `app` | Точка входа: `Application`, `MainActivity`, провайдеры диспетчеров |
| `feature:bill` | Экран расчета: `BillViewModel` (однонаправленный поток `BillAction` → `BillUiState`, разовые `BillEffect`) и Compose-компоненты |
| `core:domain` | Чистый Kotlin: модели, `Money`, `Portion`, расчет счета, парсер чека, интерфейсы репозиториев, use cases |
| `core:data` | Room: сущности, DAO, миграция со старой схемы, реализации репозиториев |
| `core:ocr` | Распознавание чека через Tesseract4Android (нативные библиотеки выровнены под страницы 16 КБ) |
| `core:report` | Рендер отчета в PNG и выдача через `FileProvider` |
| `core:designsystem` | Тема, цвета, общие Compose-компоненты, форматирование |
| `build-logic` | Convention plugins для Android, Compose, Hilt и JVM-модулей |

Зависимости направлены внутрь: `feature` и `core:*` реализации зависят от `core:domain`, домен не знает об Android.

## Сборка и тесты

```bash
./gradlew assembleDebug
./gradlew test
```
