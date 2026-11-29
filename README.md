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

## AI асистент за диагностика (Llama)

Рецепционистът/механикът описва проблема, а асистентът предлага вероятни причини,
нужна специализация (ползва се за автоматичното разпределяне), приоритет, очакван труд
и части от склада. Използва се езиковият модел **Llama 3.1** през OpenAI-съвместимо API:

| Среда | Сървър | Настройки |
|---|---|---|
| Локално | [Ollama](https://ollama.com) | по подразбиране: `http://localhost:11434/v1`, модел `llama3.1:8b` |
| Онлайн | [Groq](https://console.groq.com) (безплатен ключ) | `AI_BASE_URL=https://api.groq.com/openai/v1`, `AI_API_KEY=...`, `AI_MODEL=llama-3.1-8b-instant` |

Локално:

```powershell
ollama pull llama3.1:8b
```

Ако езиковият модел не е достъпен, системата не спира - минава на резервен режим,
който класифицира описанието по ключови думи.

## Логове

- `logs/mechtech.log` – общ лог на приложението
- `logs/events.log` – събития в системата (вход, създадени поръчки, промени на статус и т.н.)
