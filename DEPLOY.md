# Качване онлайн във Vercel

| Част | Услуга | Защо |
|---|---|---|
| Приложението | [Vercel](https://vercel.com) | пуска нашия `Dockerfile` ([Container runtime](https://vercel.com/docs/functions/runtimes/container), засега beta), всеки push обновява сайта |
| База данни | [Neon](https://neon.tech) PostgreSQL през Vercel | настройките за връзка се добавят сами |
| AI | [Groq](https://console.groq.com) | езиков модел без видеокарта на сървъра |

> Акаунтите се правят от теб. Паролите и ключовете се въвеждат само във Vercel, никога в кода.

## 1. Проектът във Vercel

1. Влез във https://vercel.com с GitHub акаунта, в който е repo-то `MechTech`.
2. **Add New → Project**, избери `MechTech`. Типът **Container** и регионът Франкфурт идват от `vercel.json`.
3. В **Environment Variables** добави:

   | Променлива | Стойност |
   |---|---|
   | `PORT` | `8080` |
   | `ADMIN_PASSWORD` | силна парола за потребителя `admin` |
   | `DEMO_PASSWORD` | парола за демо потребителите, различна от `demo123` |
   | `AI_API_KEY` | ключ от Groq (стъпка 3), може и по-късно |

   Ако не искаш примерни данни, добави `DEMO_DATA` = `false`.
4. **Deploy**. Докато няма база, приложението няма да тръгне. Това е очаквано.

## 2. База данни

1. В проекта: **Storage → Create Database → Neon**, регион **Frankfurt**, безплатен план.
2. Избери връзка с парола, а не *OIDC token authentication* - при нея липсва `PGPASSWORD`.
3. **Connect to Project** → `MechTech`, среда **Production**, без *Connection Name*.
   Vercel добавя `PGHOST_UNPOOLED`, `PGUSER`, `PGPASSWORD` и `PGDATABASE`, а приложението ги чете само.
4. **Deployments → Redeploy**. Flyway създава таблиците, после се зареждат примерните данни.

## 3. Ключ за Groq

1. В https://console.groq.com отвори **API Keys → Create API Key** и копирай ключа (започва с `gsk_`).
2. Сложи го като `AI_API_KEY` и направи **Redeploy**. Без ключ асистентът работи в резервен режим по ключови думи.
3. Моделът е `openai/gpt-oss-20b`, защото Groq [спря Llama 3.1 8B](https://console.groq.com/docs/deprecations) за обикновени
   акаунти. Друг модел се слага с `AI_MODEL`. Безплатният план позволява 100 заявки на ден за този модел.

## 4. Проверка

- `https://<адрес>/actuator/health` показва `"status":"UP"`.
- Вход с `admin` и паролата от `ADMIN_PASSWORD`.
- Демо потребители: `reception`, `ivan`, `georgi`, `stoyan`, `kalin`, `dimitar` с паролата от `DEMO_PASSWORD`.
- Отвори поръчка и натисни **Генерирай предложение**. Под текста трябва да пише `openai/gpt-oss-20b`.
- Ако сайтът дава грешка, причината е в **Logs** на проекта.

## Какво е различно онлайн

- След 5 минути без посещения Vercel спира приложението, а следващото отваряне го пуска пак. Локално при 1 процесор
  и 2 GB това отнема около 7 секунди. Преди защитата отвори сайта минута по-рано.
- Входът се пази в базата, така че спирането не изкарва никого.
- Проверката за просрочени поръчки работи само докато приложението е будно (30 секунди след старт, после на 5 минути).
- Файловете `logs/*.log` не се пазят, а същите записи се виждат в **Logs**.
- Обученият модел (Python услугата) не е качен онлайн и специализацията идва от езиковия модел. На защитата показвай двата модела
  от локалната версия.

## Резервен вариант: Render

`render.yaml` описва същия образ за [Render](https://render.com): **New → Blueprint** → repo-то, после `DB_URL`
(`jdbc:postgresql://<host>/<база>?sslmode=require`), `DB_USERNAME`, `DB_PASSWORD`, `ADMIN_PASSWORD`, `DEMO_PASSWORD`
и `AI_API_KEY`.

## Локално с production образа (по избор)

```powershell
docker build -t mechtech .
```

```powershell
docker run --rm -p 8080:8080 -e DB_URL=jdbc:postgresql://host.docker.internal:5544/mechtech -e DB_USERNAME=mechtech -e DB_PASSWORD=mechtech -e ADMIN_PASSWORD=admin123 -e AI_BASE_URL=http://host.docker.internal:11434/v1 -e AI_MODEL=llama3.1:8b -e SPRING_PROFILES_ACTIVE=default mechtech
```
