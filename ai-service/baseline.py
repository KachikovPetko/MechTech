"""Прости правила по ключови думи - отправна точка, с която сравняваме обучения модел.
Думите са същите като в KeywordDiagnosisProvider.java."""

RULES = [
    ("BRAKES", ["спир", "накладк", "диск", "скърц", "апарат", "ръчна", "brake", "pad"]),
    ("ENGINE", ["двигат", "мотор", "чука", "дими", "мощност", "масло", "прегр", "check", "свещ", "тресе",
                "engine", "smoke", "oil"]),
    ("TRANSMISSION", ["скорост", "съединит", "кутия", "предавк", "превключ", "clutch", "gear", "transmission"]),
    ("ELECTRICAL", ["акумулат", "не пали", "ток", "светлин", "лампа", "крушка", "табло", "сензор", "генерат",
                    "алтернат", "battery", "alternator", "electric"]),
    ("SUSPENSION", ["окачв", "амортис", "трака", "неравност", "кормил", "носач", "шарнир", "тампон", "дърпа",
                    "suspension", "shock"]),
    ("AIR_CONDITIONING", ["климат", "студено", "отоплен", "парно", "фреон", "вентилат", "a/c", "aircon"]),
    ("BODYWORK", ["каросер", "удар", "вдлъбн", "драскот", "ръжда", "броня", "калник", "врата", "body"]),
]


def predict(text):
    text = text.lower()
    best, best_score = "GENERAL", 0
    for label, words in RULES:
        score = sum(word in text for word in words)
        if score > best_score:
            best, best_score = label, score
    return best
