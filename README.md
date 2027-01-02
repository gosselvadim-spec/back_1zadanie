# FEFU Kitchen Service

[![CI](https://github.com/gosselvadim-spec/back_1zadanie/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/gosselvadim-spec/back_1zadanie/actions/workflows/ci.yml?query=branch%3Amain)

## CI/CD

GitHub Actions запускает компиляцию, unit-тесты, интеграционные тесты и сборку исполняемого JAR при каждом push в `main` и при создании или обновлении pull request в `main`.

Интеграционные тесты используют PostgreSQL 18 в Testcontainers. Отчёты тестов и логи сохраняются как артефакт `test-results-and-logs` даже при падении проверки. После успешной сборки JAR доступен в артефакте `executable-jar`.

- Успешный pull request: [PR #9](https://github.com/gosselvadim-spec/back_1zadanie/pull/9)
- Pull request с намеренно сломанным тестом: [PR #10](https://github.com/gosselvadim-spec/back_1zadanie/pull/10).
- Запуски CI в основной ветке: [GitHub Actions](https://github.com/gosselvadim-spec/back_1zadanie/actions/workflows/ci.yml?query=branch%3Amain)

## Требования к окружению

- Java 21;
- Maven 3.9 или новее;
- PostgreSQL 18 для запуска приложения;
- Docker Desktop или Docker Engine для запуска интеграционных тестов через Testcontainers.

Параметры подключения к PostgreSQL задаются переменными окружения:

```text
DB_URL=jdbc:postgresql://localhost:5432/mydb
DB_USERNAME=user
DB_PASSWORD=password
APP_ADMIN_PASSWORD=<пароль администратора при первой инициализации>
```

Миграции базы данных применяются автоматически через Flyway.

## Сборка

```bash
mvn clean package
```

Для выполнения интеграционных тестов Docker должен быть запущен.

## Запуск из собранного JAR

```bash
DB_URL=jdbc:postgresql://localhost:5432/mydb \
DB_USERNAME=user \
DB_PASSWORD=password \
APP_ADMIN_PASSWORD=admin123 \
java -jar target/fefu-z-1.0-SNAPSHOT.jar
```

В PowerShell:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/mydb"
$env:DB_USERNAME = "user"
$env:DB_PASSWORD = "password"
$env:APP_ADMIN_PASSWORD = "admin123"
java -jar target/fefu-z-1.0-SNAPSHOT.jar
```
