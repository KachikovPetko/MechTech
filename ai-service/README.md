# ai-service - обучен модел за специализацията

Малка Python услуга. По описанието на проблема от клиента определя каква специализация трябва на механика
(8 класа, същите като `Specialization` в Java). Моделът е TF-IDF + логистична регресия (scikit-learn).

## Команди

Изпълняват се в папка `ai-service`. Нужен е Python 3.12.

```powershell
python -m venv .venv
```

```powershell
.venv\Scripts\python -m pip install -r requirements.lock.txt
```

| Какво | Команда |
|---|---|
| Тестове | `.venv\Scripts\python -m pytest` |
| Обучаване на нова версия | `.venv\Scripts\python train.py --version v3 --features char` |
| Проверка на прага за качество | `.venv\Scripts\python ml_gate.py artifacts/v3/evaluation.json` |
| Активиране или връщане на версия | `.venv\Scripts\python activate.py v1`, после `docker compose restart ai-service` |
| Пускане без Docker | `.venv\Scripts\python app.py` |

## API

| Заявка | Отговор |
|---|---|
| `GET /health` | 200 `{"status":"UP","modelVersion":"v1"}` или 503, ако няма зареден проверен модел |
| `POST /suggest` с `{"description":"..."}` | 200 `{"specialization":"BRAKES","confidence":0.87,"modelVersion":"v1"}`; 400 при невалиден вход; 503 без модел |

## Файлове

| Файл | За какво е |
|---|---|
| `data/train.csv`, `data/evaluation.csv` | описания за обучение (504) и за оценка (64) |
| `dataset.py` | проверка на данните: празни, повторени, липсващ клас, еднакъв текст в двете извадки |
| `train.py` | обучава и публикува неизменяема версия в `artifacts/<версия>/` |
| `ml_gate.py` | праг: macro-F1 поне 0.70 и примери за всеки клас |
| `registry.py`, `activate.py` | проверка (SHA-256, класове, библиотеки, праг) и смяна на активната версия |
| `app.py` | Flask услугата, пусната с waitress |
| `MODEL_CARD.md` | резултати и ограничения на модела |
