# MechTech – Автосервиз

Информационна система за автосервиз: автомобили, ремонтни поръчки, резервни части,
механици и справки. Курсов проект, ТУ – Варна.

Пълна документация (анализ, UML, ER модел на Чен, схема на базата, AI, тестове): [docs/documentation.md](docs/documentation.md)

## Технологии

- Java 21, Spring Boot 4 (Web MVC, Security, Data JPA / Hibernate, Validation)
- PostgreSQL 17 + Flyway миграции
- Thymeleaf за графичния интерфейс
- Log4j2 за логове и регистриране на събития
- JUnit 5, Mockito, Testcontainers
- Python 3.12, scikit-learn, Flask - обучен модел за специализацията ([ai-service](ai-service/README.md))
- GitHub Actions - тестове, обучение на модела и E2E проверка

## Стартиране локално

Трябват само Java 21 и Docker.

```powershell
docker compose up -d
```

Това пуска базата (порт 5544) и Python услугата с обучения модел (порт 8000).

```powershell
.\mvnw.cmd spring-boot:run
```

Приложението се отваря на http://localhost:8080 - вход с `admin` / `admin123`.

За демо данни (служители, клиенти, склад, поръчки) при празна база:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--app.demo-data=true"
```

Ако базата вече има записи, примерните данни се добавят веднъж с `--app.demo-data-append=true` след горния аргумент.

Цялата система в Docker, без Java на компютъра:

```powershell
docker compose --profile app up -d --build
```

Демо потребители: `reception`, `ivan`, `georgi`, `stoyan`, `kalin`, `dimitar` с парола `demo123`.

## Онлайн версия

https://mechtech-chi.vercel.app

Как се качва във Vercel (с база в Neon и AI през Groq) - стъпка по стъпка в [DEPLOY.md](DEPLOY.md).

## Тестове

```powershell
.\mvnw.cmd verify
```

Интеграционните тестове вдигат собствена PostgreSQL база през Testcontainers, затова Docker трябва да е пуснат.

| Вид | Къде | Какво проверява |
|---|---|---|
| Unit (JUnit 5 + Mockito) | `service`, `ai`, `model` | разпределяне по специализация/натоварване, права за статусите, сметката, склад, AI парсване и резервен режим |
| Интеграционни (Testcontainers) | `integration` | целия процес поръчка → работа → приключване → известия → справки, просрочени поръчки, оптимистично заключване |
| Функционални (MockMvc) | `functional` | вход, достъп по роли, формите, CSRF, 3D изглед и линк за собственика, REST API с Basic auth, грешки като JSON, Swagger |

Python тестовете са описани в [ai-service/README.md](ai-service/README.md). Проверка на цялата система в отделна среда
(порт 19001, празна база, без Llama) - същата, която пуска GitHub Actions:

```powershell
docker compose -p mechtech-ci -f docker-compose.yml -f docker-compose.ci.yml --profile app up -d --build --wait
```

```powershell
python e2e/check.py http://127.0.0.1:19001
```

```powershell
docker compose -p mechtech-ci -f docker-compose.yml -f docker-compose.ci.yml --profile app down -v
```

## 3D изглед на колата

`/orders/{id}/car` показва 3D модел на колата с проблемните части в червено. Моделите са в `src/main/resources/static/models`
и се генерират отново (нужен е Python с numpy) с:

```powershell
python tools/car-model/build_body.py
```

Собственикът вижда същото на `/track/{код}` без вход - линкът се копира от страницата на поръчката.

## REST API и документация

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

API-то е под `/api/**` и приема HTTP Basic (потребител и парола от системата) или сесията от браузъра.
Правата са същите като в интерфейса - например механик не може да вижда всички поръчки.
Грешките се връщат като JSON (Problem Details).

| Метод | Адрес | Описание |
|---|---|---|
| GET | `/api/orders?status=&mechanicId=&carId=&from=&to=` | търсене на поръчки |
| GET | `/api/orders/{id}` | поръчка с диагностика, труд и части |
| POST | `/api/orders` | нова поръчка (с автоматично разпределяне) |
| POST | `/api/orders/{id}/status` | смяна на статус |
| POST | `/api/orders/{id}/assign`, `/auto-assign` | разпределяне към механик |
| GET | `/api/cars`, `/api/cars/{id}/history`, `/api/customers` | автомобили, история, клиенти |
| GET | `/api/parts?lowOnly=true`, `/api/mechanics` | склад и натовареност |
| GET | `/api/reports/orders-by-status`, `/revenue`, `/revenue/daily`, `/parts`, `/mechanics` | справки по период |
| GET | `/api/notifications` | известия |
| POST | `/api/ai/diagnose` | AI предложение за диагностика |

Пример:

```powershell
curl.exe -u admin:admin123 "http://localhost:8080/api/reports/revenue?from=2026-11-01&to=2026-11-30"
```

## AI асистент за диагностика

Рецепционистът/механикът описва проблема, а асистентът предлага вероятни причини,
нужна специализация (ползва се за автоматичното разпределяне), приоритет, очакван труд
и части от склада. Работят два модела:

1. **Обучен модел** (scikit-learn, папка `ai-service`) определя специализацията и показва увереност и версия.
2. **Llama 3.1** предлага причините, приоритета, труда, частите и съвета. Ако обученият модел е под 20% увереност,
   и специализацията е от нея.

Езиковият модел се ползва през OpenAI-съвместимо API:

| Среда | Сървър | Настройки |
|---|---|---|
| Локално | [Ollama](https://ollama.com) | по подразбиране: `http://localhost:11434/v1`, модел `llama3.1:8b` |
| Онлайн | [Groq](https://console.groq.com) (безплатен ключ) | `AI_BASE_URL=https://api.groq.com/openai/v1`, `AI_API_KEY=...`, `AI_MODEL=openai/gpt-oss-20b` |

Локално:

```powershell
ollama pull llama3.1:8b
```

Ако някой от моделите не е достъпен, системата не спира. Без Llama причините са типичните за специализацията,
а без обучения модел специализацията е от Llama или по ключови думи.

## Логове

- `logs/mechtech.log` – общ лог на приложението
- `/actuator/metrics/mechtech.classifier.requests` – колко пъти обученият модел е отговорил, закъснял или отказал (само за администратор)
- `logs/events.log` – събития в системата (вход, създадени поръчки, промени на статус и т.н.)
