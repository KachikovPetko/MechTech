# Качване онлайн (безплатно)

| Част | Услуга | Защо |
|---|---|---|
| Приложението | [Render](https://render.com) - Free Web Service | качва се директно от GitHub, всеки push обновява сайта |
| База данни | [Neon](https://neon.tech) - Free PostgreSQL | не изтича след месец |
| AI (Llama) | [Groq](https://console.groq.com) - безплатен API ключ | бърз Llama 3.1, без нужда от видеокарта на сървъра |

> Акаунтите се правят от теб. Паролите и ключовете се въвеждат само в Render, никога в кода.

## 1. База данни в Neon

1. Влез в https://neon.tech (може с GitHub) и създай проект, напр. `mechtech`, регион **Frankfurt**.
2. В **Connection Details** избери *Java* / *JDBC* или вземи стандартния адрес. Той изглежда така:
   `postgresql://USER:PASSWORD@ep-xxxx.eu-central-1.aws.neon.tech/neondb?sslmode=require`
3. От него ти трябват три стойности:
   - `DB_URL` = `jdbc:postgresql://ep-xxxx.eu-central-1.aws.neon.tech/neondb?sslmode=require`
     (отпред `jdbc:`, без потребителя и паролата)
   - `DB_USERNAME` = `USER`
   - `DB_PASSWORD` = `PASSWORD`

Таблиците се създават автоматично от Flyway при първото стартиране.

## 2. Ключ за Groq

1. Влез в https://console.groq.com, отвори **API Keys** и натисни **Create API Key**.
2. Копирай ключа (започва с `gsk_`). Това е `AI_API_KEY`.
3. Провери в **Models**, че `llama-3.1-8b-instant` е наличен. Ако е сменен, ползвай друг Llama модел от списъка и го сложи в `AI_MODEL`.

## 3. Приложението в Render

1. Влез в https://render.com с GitHub акаунта, в който е repo-то `MechTech`.
2. **New → Blueprint**, избери repo-то. Render чете `render.yaml` и създава услугата `mechtech`.
3. Попълни стойностите, които иска (не стоят в GitHub):

   | Променлива | Стойност |
   |---|---|
   | `DB_URL` | от стъпка 1 |
   | `DB_USERNAME` | от стъпка 1 |
   | `DB_PASSWORD` | от стъпка 1 |
   | `ADMIN_PASSWORD` | парола за потребителя `admin` (измисли силна) |
   | `AI_API_KEY` | от стъпка 2 |

   По избор: `DEMO_PASSWORD` - парола за демо потребителите (по подразбиране `demo123`),
   `DEMO_DATA=false`, ако не искаш демо данни.
4. **Apply**. Първият билд отнема около 5-8 минути. После сайтът е на адрес от вида
   `https://mechtech-xxxx.onrender.com`.

### Без Blueprint (ръчно)

**New → Web Service** → repo-то → Runtime: **Docker**, Instance: **Free**, Health Check Path: `/actuator/health`,
и добави променливите от таблицата горе + `SPRING_PROFILES_ACTIVE=prod`.

## 4. Проверка

- `https://<адрес>/actuator/health` показва `{"status":"UP"}`.
- Вход с `admin` и паролата от `ADMIN_PASSWORD`.
- Демо потребители (ако `DEMO_DATA=true`): `reception`, `ivan`, `georgi`, `stoyan`, `dimitar` с паролата от `DEMO_PASSWORD`.
- Отвори поръчка и натисни **Генерирай предложение**. Под текста трябва да пише `llama-3.1-8b-instant`.
  Ако пише „резервен режим“, провери `AI_API_KEY` и `AI_MODEL`.

## Обученият модел онлайн

Python услугата не се качва в безплатния план: Render приспива безплатните услуги, а събуждането е много над лимита
от 1,5 секунди. Затова `AI_CLASSIFIER_ENABLED=false` и онлайн специализацията идва от Llama.
Локално и в Docker работят и двата модела. На защитата ги показвай от локалната версия.

## Важно за безплатния план

- Render „приспива“ сайта след около 15 минути без посещения. Първото отваряне след това отнема 30-60 секунди.
  Преди защитата отвори сайта минута по-рано.
- Логовете се виждат в Render → **Logs**. Файловете `logs/*.log` на сървъра се трият при всеки рестарт.
- Всеки `git push` към `main` прави нов deploy автоматично.

## Локално с production образа (по избор)

```powershell
docker build -t mechtech .
```

```powershell
docker run --rm -p 8080:8080 -e DB_URL=jdbc:postgresql://host.docker.internal:5544/mechtech -e DB_USERNAME=mechtech -e DB_PASSWORD=mechtech -e ADMIN_PASSWORD=admin123 -e AI_BASE_URL=http://host.docker.internal:11434/v1 -e AI_MODEL=llama3.1:8b -e SPRING_PROFILES_ACTIVE=default mechtech
```
