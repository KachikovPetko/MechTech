# MechTech – Автосервиз

Информационна система за автосервиз: автомобили, ремонтни поръчки, резервни части,
механици и справки. Курсов проект, ТУ – Варна.

## Технологии

- Java 21, Spring Boot 4 (Web MVC, Security, Data JPA / Hibernate, Validation)
- PostgreSQL 17 + Flyway миграции
- Thymeleaf за графичния интерфейс
- Log4j2 за логове и регистриране на събития
- JUnit 5, Mockito, Testcontainers

## Стартиране локално

Трябват само Java 21 и Docker.

```powershell
docker compose up -d
```

```powershell
.\mvnw.cmd spring-boot:run
```

Приложението се отваря на http://localhost:8080

## Тестове

```powershell
.\mvnw.cmd verify
```

Интеграционните тестове вдигат собствена PostgreSQL база през Testcontainers, затова Docker трябва да е пуснат.

## Логове

- `logs/mechtech.log` – общ лог на приложението
- `logs/events.log` – събития в системата (вход, създадени поръчки, промени на статус и т.н.)
