# fefu-z

[![CI](https://github.com/gosselvadim-spec/back_1zadanie/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/gosselvadim-spec/back_1zadanie/actions/workflows/ci.yml?query=branch%3Amain)

## Что нужно установить

- Java 21
- Maven 3.9 или новее
- PostgreSQL 18
- Docker для интеграционных тестов

Переменные приложения:

```text
DB_URL=jdbc:postgresql://localhost:5432/mydb
DB_USERNAME=user
DB_PASSWORD=password
APP_ADMIN_PASSWORD=admin123
```

Миграции базы применяются Flyway.

## Сборка и тесты

```bash
mvn clean package
```

Интеграционные тесты запускают PostgreSQL 18 через Testcontainers.

## Запуск JAR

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

## Ссылки

- Успешный PR: https://github.com/gosselvadim-spec/back_1zadanie/pull/9
- PR с ошибкой в тесте: https://github.com/gosselvadim-spec/back_1zadanie/pull/10
- Успешный запуск в main: https://github.com/gosselvadim-spec/back_1zadanie/actions/runs/53287698092
