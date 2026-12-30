# Документация на курсов проект

<div align="center">

**ТЕХНИЧЕСКИ УНИВЕРСИТЕТ – ВАРНА**

Факултет по изчислителна техника и автоматизация

Катедра „Софтуерни и интернет технологии“

Специалност: [специалност]

---

## Курсов проект

# Информационна система „Автосервиз“ (MechTech)

---

| Студент | Факултетен номер |
|---|---|
| Петко Качиков | [ф.н.] |
| [Име Фамилия] | [ф.н.] |

Варна, 2026

</div>

> Попълни името на втория студент, специалността и факултетните номера. Провери и името на факултета и катедрата.

---

## Съдържание

1. [Задание](#1-задание)
2. [Анализ на проблема](#2-анализ-на-проблема)
3. [Проектиране на системата](#3-проектиране-на-системата)
4. [Реализация на системата](#4-реализация-на-системата)
5. [Функционалност с изкуствен интелект](#5-функционалност-с-изкуствен-интелект)
6. [Тестови резултати](#6-тестови-резултати)
7. [Стартиране и внедряване](#7-стартиране-и-внедряване)
8. [План и история на разработката](#8-план-и-история-на-разработката)
9. [Ръководство за потребителя](#9-ръководство-за-потребителя)

---

## 1. Задание

**XI. Автосервиз**

Да се разработи информационна система – Автосервиз. Програмата съхранява и обработва данни за автомобили,
ремонтни поръчки и резервни части. Системата позволява множествен достъп.

Системата поддържа потребители администратор, приемчик и механик с различни роли за достъп до
функционалностите в системата.

Операции за работа с потребители:

- Създаване на приемчици и механици от администратор;
- Регистриране на клиенти и техните автомобили от приемчик;
- Поддържане на профили на механиците със специализация и заетост.

Системата поддържа операции за работа с ремонтни поръчки:

- Създаване на поръчка (автомобил, пробег, описание на проблема, приоритет);
- Разпределяне на поръчките към механици според специализацията и заетостта;
- Въвеждане на диагностика, извършен труд и вложени резервни части;
- Приемане на части от доставчик и изписване към ремонтна поръчка;
- Промяна на статуса на поръчката и изчисляване на дължимата сума за труд и части.

Системата поддържа справки по произволен период за:

- Ремонтни поръчки по статус, автомобил и механик;
- История на ремонтите за избран автомобил;
- Наличности и разход на резервни части;
- Приходи от услуги и натовареност на механиците.

Системата поддържа известия за събития:

- Приключен ремонт и готов автомобил за получаване;
- Недостатъчна наличност на необходима резервна част;
- Просрочена ремонтна поръчка.

Общи изисквания: Spring приложение, релационна база данни, слой за достъп до данните с JPA (Hibernate),
графичен интерфейс, модул за регистриране на събития с Log4j, API документация, JUnit, функционални и
интеграционни тестове, контрол на версиите с git и поне една функционалност с изкуствен интелект,
достъпна през потребителския интерфейс.

> В системата ролята „приемчик“ е наречена **Рецепционист**.

---

## 2. Анализ на проблема

### 2.1 Функционални изисквания

Изискванията са извлечени от заданието и допълнени след анализ на работата в автосервиз.

| № | Изискване | Роля | Реализация |
|---|---|---|---|
| Ф1 | Вход в системата с потребителско име и парола | всички | форма за вход, Spring Security, BCrypt |
| Ф2 | Създаване на рецепционисти и механици; деактивиране; смяна на парола | админ | `/admin/users` |
| Ф3 | Профил на механик: специализация, часова ставка, капацитет (макс. поръчки), наличност | админ, механик | `/mechanics`, `/mechanics/me` |
| Ф4 | Регистриране и търсене на клиенти | рецепционист | `/customers` |
| Ф5 | Регистриране на автомобили към клиент (рег. номер, VIN, марка, модел, година, двигател, пробег) | рецепционист | `/customers/{id}/cars/new` |
| Ф6 | Създаване на поръчка: автомобил, пробег, описание, приоритет, нужна специализация, срок | рецепционист | `/orders/new` |
| Ф7 | Автоматично разпределяне по специализация и заетост; ръчно разпределяне | рецепционист | `AssignmentStrategy` |
| Ф8 | Въвеждане на диагностика, извършен труд (часове × ставка) и вложени части | механик | страница на поръчката |
| Ф9 | Склад: части, доставчици, приемане на доставки, изписване към поръчка, връщане | рецепционист, механик | `/parts`, `/suppliers` |
| Ф10 | Статуси на поръчката с правила кой какво може да сменя | всички | `OrderStatusPolicy` |
| Ф11 | Автоматично изчисляване на дължимата сума (труд + части) | система | `RepairOrder.recalculateTotals()` |
| Ф12 | Справки по период: поръчки по статус/кола/механик, история на кола, наличности и разход на части, приходи и натовареност | админ, рецепционист | `/reports/*` |
| Ф13 | Известия: готов автомобил, недостатъчна наличност, просрочена поръчка (+ нова поръчка за механика) | всички | камбанка в менюто |
| Ф14 | AI асистент за диагностика: обучен модел за специализацията + езиков модел за причини и части | рецепционист, механик | бутон „AI предложение“ |
| Ф15 | REST API за външни клиенти с документация | всички | `/api/**`, Swagger UI |
| Ф16 | Регистриране на всички важни събития в отделен лог | система | Log4j2, `logs/events.log` |
| Ф17 | 3D модел на колата с оцветени проблемни части; завъртане, чертеж/цветен изглед, разглобяване | всички | `/orders/{id}/car` |
| Ф18 | Личен линк, с който собственикът следи ремонта без вход | собственик | `/track/{код}` |

**Нефункционални изисквания**

- **Множествен достъп** - уеб приложение, много потребители едновременно; оптимистично заключване (`@Version`) на поръчките и частите, за да не се презаписват промени.
- **Сигурност** - роли, CSRF защита на формите, пароли с BCrypt, пароли и ключове само в променливи на средата.
- **Надеждност** - при недостъпен AI модел системата продължава в резервен режим. Чакането за обучения модел е до 1500 ms общо.
- **Измерено качество** - нов модел се публикува само при macro-F1 поне 0.70 върху отделна извадка.
- **Проследимост** - всяка заявка има номер (`X-Request-Id`), който е еднакъв в логовете на Spring и на Python услугата.
- **Преносимост** - Docker образ; може да се качи онлайн (Vercel + Neon + Groq).

### 2.2 Избор на технологии

| Област | Избор | Защо | Разгледани алтернативи |
|---|---|---|---|
| Език | Java 21 (LTS) | изискване на курса, records, switch изрази | Java 17 |
| Рамка | Spring Boot 4.1 | изискване; DI, автоконфигурация, вграден Tomcat | - |
| Уеб/GUI | Spring MVC + Thymeleaf + Bootstrap 5 | сървърно рендиране, един проект, без отделен frontend | React + REST |
| Сигурност | Spring Security 7 | роли, форма за вход, HTTP Basic за API, CSRF | собствена реализация |
| База данни | PostgreSQL 17 | безплатна, надеждна, има безплатен хостинг (Neon) | MySQL, MS SQL, Oracle |
| ORM | Spring Data JPA + Hibernate 7 | изискване (JPA/Hibernate), репозитории, Specifications | JDBC/DAO ръчно |
| Миграции | Flyway | версионирана схема, едно и също на всички машини | `ddl-auto=update` |
| Логове | Log4j2 | изискване (Log4j), отделен логър за събития | Logback |
| API документация | springdoc-openapi (OpenAPI 3 + Swagger UI) | генерира се от кода | ръчна документация |
| AI - специализация | Python 3.12, scikit-learn, Flask, waitress | технологиите от упражненията; малък, бърз и измерим модел | правила по ключови думи |
| AI - причини и части | Llama 3.1 локално (Ollama), gpt-oss-20b онлайн (Groq) | безплатен модел, OpenAI-съвместимо API | платени API |
| CI | GitHub Actions | тестове, обучение и E2E при всеки push | ръчно пускане |
| Наблюдение | Spring Actuator + Micrometer | метрики за успех, timeout и отказ на модела | само логове |
| Тестове | JUnit 5, Mockito, AssertJ, MockMvc, Testcontainers | unit, функционални и интеграционни срещу истинска PostgreSQL | H2 в паметта |
| Билд | Maven Wrapper | не изисква инсталиран Maven | Gradle |
| Внедряване | Docker, Vercel, Neon | пуска същия Docker образ, автоматичен deploy от GitHub | Render, VPS |

### 2.3 Структура на проекта (архитектурен модел)

Избран е **слоест (layered) архитектурен модел** с **MVC** за уеб частта. Всеки слой зависи само от слоя под него,
а зависимостите се подават чрез **Dependency Injection** (конструктори).

```mermaid
flowchart TB
    subgraph Клиенти
        B[Браузър<br/>Thymeleaf страници]
        E[Външен клиент / Swagger UI<br/>REST + JSON]
    end
    subgraph Презентационен слой
        C1[web - MVC контролери]
        C2[api - REST контролери + DTO]
        SEC[security - Spring Security]
    end
    subgraph Бизнес слой
        S[service - бизнес логика]
        AS[assignment - стратегия за разпределяне]
        AI[ai - AI асистент]
        EV[event + слушатели - известия]
        R[report - справки]
        LOG[EventLogService - Log4j2]
    end
    subgraph Слой за данни
        REP[repository - Spring Data JPA]
        M[model - JPA обекти]
    end
    DB[(PostgreSQL<br/>Flyway миграции)]
    LLM[[Езиков модел<br/>Ollama / Groq]]
    ML[[ai-service: Python<br/>TF-IDF + логистична регресия]]

    B --> SEC --> C1
    E --> SEC --> C2
    C1 --> S
    C2 --> S
    S --> AS
    S --> EV
    S --> LOG
    C1 --> AI
    C2 --> AI
    AI --> LLM
    AI --> ML
    C1 --> R
    C2 --> R
    S --> REP
    R --> REP
    AI --> REP
    REP --> M
    REP --> DB
```

Структура на пакетите (`bg.tuvarna.mechtech`):

```
model/            JPA обекти и изброими типове (enums)
repository/       Spring Data репозитории, динамични заявки (Specifications)
service/          бизнес логика: потребители, клиенти, коли, поръчки, склад, известия
  assignment/     стратегия за разпределяне на поръчки
  event/          събития (статус сменен, поръчка разпределена, ниска наличност...)
  report/         справки по период
  dto/            помощни обекти (филтри, натовареност)
ai/               AI асистент - клиент към модела, източници на предложения
security/         конфигурация на сигурността, текущ потребител
web/              MVC контролери + форми (web/form)
api/              REST контролери + DTO (api/dto)
config/           начални данни, часовник, планирани задачи, OpenAPI
exception/        бизнес грешки
resources/
  db/migration/   Flyway SQL миграции (V1 - V6)
  templates/      Thymeleaf страници
  static/models/  3D моделите на шестте каросерии (GLB)
  log4j2-spring.xml
```

Извън Java приложението:

```
ai-service/       Python услуга с обучения модел (данни, обучение, версии, API, тестове)
tools/car-model/  скриптът, който генерира 3D моделите
e2e/              проверка на цялата система през REST API
.github/workflows CI: Java тестове, модел, E2E
```

### 2.4 Дефиниция на модулите

| Модул | Отговорност | Основни класове |
|---|---|---|
| Потребители и сигурност | вход, роли, служители, профили на механици | `SecurityConfig`, `UserService`, `MechanicService`, `AppUserDetailsService` |
| Клиенти и автомобили | регистрация, търсене, история | `CustomerService`, `CarService` |
| Ремонтни поръчки | създаване, разпределяне, статуси | `OrderService`, `OrderStatusPolicy`, `SpecializationWorkloadStrategy` |
| Работа по поръчка | диагностика, труд, части, сметка | `OrderWorkService` |
| Склад | части, доставчици, доставки, наличности | `InventoryService` |
| Известия | създаване по събития, просрочени поръчки | `NotificationEventListener`, `OverdueOrderChecker`, `NotificationService` |
| Справки | заявки по период, табло | `ReportService` |
| AI асистент | предложение за диагностика | `DiagnosisAssistantService`, `HttpSpecializationClassifier`, `LlmDiagnosisProvider`, `KeywordDiagnosisProvider` |
| Обучен модел (Python) | специализация по описание, версии на модела | `train.py`, `registry.py`, `ml_gate.py`, `app.py` |
| 3D изглед | кои части са проблемни, вид каросерия, страница за собственика | `ProblemLocator`, `CarZone`, `BodyStyle`, `CarViewController` |
| REST API | JSON достъп до функционалностите | `OrderApiController`, `CatalogApiController`, `ReportApiController` |
| Регистриране на събития | одит на действията | `EventLogService`, `AuthenticationEventsListener` |

---

## 3. Проектиране на системата

### 3.1 Проектиране на модулите

**База данни.** Нормализирана релационна схема (3НФ) с 11 таблици. Паричните суми са `NUMERIC(10,2)`,
ограниченията се пазят и в базата (`CHECK`, `UNIQUE`, външни ключове), не само в кода. Изписаната част пази цената
към момента на изписване, за да не се променя сметката при смяна на цената.

**Бизнес логика.** Всяка операция е в `@Transactional` метод на услуга. Правилата (кой може да сменя статус,
капацитет на механик, наличност в склада, пробег не по-малък от предишния) са в услугите, а не в контролерите.
Страничните ефекти (известия) не са вградени в логиката, а се случват чрез събития.

**Графичен интерфейс.** Thymeleaf шаблони с общ layout (меню според ролята, камбанка с известия, flash съобщения).
Bootstrap 5 за адаптивен дизайн, Chart.js за графиката с приходи. Собствената тема е в `static/css/app.css` - метални
повърхности и цветовете на нагрята стомана за акценти. Анимациите показват състояние: докъде е стигнала поръчката, уред
за натоварването на механика, движеща се лента под менюто, докато сървърът работи. При `prefers-reduced-motion` са изключени.
По-рядко ползваните раздели (клиенти, автомобили, механици, служители, API) са събрани в меню „Управление“.

**Валута.** Всички суми са в евро. Въведените преди това в лева са превърнати с миграция `V4` по фиксирания курс 1.95583,
а общите суми на поръчките са сметнати наново от редовете им, за да съвпадат до цент.

### 3.2 UML диаграми

#### Use Case диаграма

```mermaid
flowchart LR
    A((Администратор))
    R((Рецепционист))
    M((Механик))
    T((Таймер))

    subgraph SYS["Система Автосервиз"]
        UC1([Вход в системата])
        UC2([Управление на служители])
        UC3([Профил на механик])
        UC4([Регистриране на клиент и кола])
        UC5([Създаване на поръчка])
        UC6([Разпределяне към механик])
        UC7([AI предложение за диагностика])
        UC8([Диагностика, труд, части])
        UC9([Смяна на статус])
        UC10([Приемане на доставка])
        UC11([Справки по период])
        UC12([Известия])
        UC13([Проверка за просрочени поръчки])
    end

    A --- UC1 & UC2 & UC3 & UC11 & UC12
    R --- UC1 & UC4 & UC5 & UC6 & UC7 & UC9 & UC10 & UC11 & UC12
    M --- UC1 & UC3 & UC7 & UC8 & UC9 & UC12
    T --- UC13
    UC5 -. include .-> UC6
    UC13 -. extend .-> UC12
```

#### Клас диаграма (модел на данните)

```mermaid
classDiagram
    direction LR
    class AppUser {
        Long id
        String username
        String passwordHash
        String fullName
        Role role
        boolean enabled
    }
    class MechanicProfile {
        Specialization specialization
        BigDecimal hourlyRate
        int maxActiveOrders
        boolean available
    }
    class Customer {
        String firstName
        String lastName
        String phone
        String email
        getFullName()
    }
    class Car {
        String licensePlate
        String vin
        String make
        String model
        Integer productionYear
        Integer currentMileage
        BodyStyle bodyStyle
        getShape()
    }
    class RepairOrder {
        Integer mileage
        String problemDescription
        String diagnosis
        Priority priority
        OrderStatus status
        Specialization requiredSpecialization
        LocalDateTime dueDate
        BigDecimal laborTotal
        BigDecimal partsTotal
        BigDecimal totalAmount
        String aiSuggestion
        Long version
        recalculateTotals()
        isOverdue()
    }
    class LaborEntry {
        String description
        BigDecimal hours
        BigDecimal hourlyRate
        getTotal()
    }
    class Part {
        String partNumber
        String name
        BigDecimal unitPrice
        int quantityInStock
        int minQuantity
        Long version
        isLowStock()
    }
    class OrderPart {
        int quantity
        BigDecimal unitPrice
        getTotal()
    }
    class Supplier {
        String name
        String phone
    }
    class PartDelivery {
        int quantity
        BigDecimal unitCost
        LocalDateTime deliveredAt
    }
    class Notification {
        NotificationType type
        String message
        Role recipientRole
        boolean read
    }
    class OrderStatus {
        <<enumeration>>
        NEW
        ASSIGNED
        IN_PROGRESS
        WAITING_PARTS
        COMPLETED
        DELIVERED
        CANCELLED
        canMoveTo(next)
    }

    AppUser "1" -- "0..1" MechanicProfile
    Customer "1" -- "*" Car : притежава
    Car "1" -- "*" RepairOrder
    MechanicProfile "0..1" -- "*" RepairOrder : изпълнява
    RepairOrder "1" *-- "*" LaborEntry
    RepairOrder "1" *-- "*" OrderPart
    OrderPart "*" -- "1" Part
    PartDelivery "*" -- "1" Part
    PartDelivery "*" -- "1" Supplier
    Notification "*" -- "0..1" RepairOrder
    Notification "*" -- "0..1" Part
    Notification "*" -- "0..1" AppUser : получател
    RepairOrder ..> OrderStatus
```

#### Клас диаграма (бизнес слой и шаблони)

```mermaid
classDiagram
    direction TB
    class OrderService {
        +create(OrderForm) RepairOrder
        +autoAssign(orderId) boolean
        +assignTo(orderId, mechanicId)
        +changeStatus(orderId, status)
    }
    class AssignmentStrategy {
        <<interface>>
        +selectMechanic(spec, candidates) Optional~MechanicProfile~
    }
    class SpecializationWorkloadStrategy
    class OrderStatusPolicy {
        +canChange(role, isOwner, from, to)$ boolean
    }
    class ApplicationEventPublisher {
        <<Spring>>
    }
    class NotificationEventListener {
        +onStatusChanged(OrderStatusChangedEvent)
        +onAssigned(OrderAssignedEvent)
        +onLowStock(LowStockEvent)
        +onShortage(PartShortageEvent)
    }
    class DiagnosisAssistantService {
        +suggest(text, carId, mileage) DiagnosisSuggestion
        +suggestForOrder(orderId)
    }
    class DiagnosisProvider {
        <<interface>>
        +suggest(request, catalog) DiagnosisSuggestion
    }
    class LlmDiagnosisProvider
    class KeywordDiagnosisProvider
    class LlmClient {
        +chat(system, user) String
    }

    OrderService --> AssignmentStrategy : Strategy
    AssignmentStrategy <|.. SpecializationWorkloadStrategy
    OrderService ..> OrderStatusPolicy
    OrderService --> ApplicationEventPublisher : публикува събития
    ApplicationEventPublisher ..> NotificationEventListener : Observer
    DiagnosisAssistantService --> LlmDiagnosisProvider
    DiagnosisAssistantService --> KeywordDiagnosisProvider : резервен режим
    DiagnosisProvider <|.. LlmDiagnosisProvider
    DiagnosisProvider <|.. KeywordDiagnosisProvider
    LlmDiagnosisProvider --> LlmClient
```

#### Диаграма на състоянията на поръчка

```mermaid
stateDiagram-v2
    [*] --> NEW : рецепционист създава
    NEW --> ASSIGNED : разпределяне (авт./ръчно)
    ASSIGNED --> NEW : отменено разпределяне
    ASSIGNED --> IN_PROGRESS : механикът започва
    IN_PROGRESS --> WAITING_PARTS : липсва част
    WAITING_PARTS --> IN_PROGRESS : частта е доставена
    IN_PROGRESS --> COMPLETED : диагностика + труд въведени
    COMPLETED --> IN_PROGRESS : връщане за доработка
    COMPLETED --> DELIVERED : колата е предадена
    NEW --> CANCELLED
    ASSIGNED --> CANCELLED
    IN_PROGRESS --> CANCELLED
    WAITING_PARTS --> CANCELLED
    DELIVERED --> [*]
    CANCELLED --> [*]
```

#### Sequence диаграма - нова поръчка с автоматично разпределяне

```mermaid
sequenceDiagram
    actor R as Рецепционист
    participant C as OrderController
    participant S as OrderService
    participant MS as MechanicService
    participant ST as SpecializationWorkloadStrategy
    participant DB as RepairOrderRepository
    participant EP as ApplicationEventPublisher
    participant NL as NotificationEventListener

    R->>C: POST /orders (кола, пробег, описание, приоритет, специализация)
    C->>S: create(form)
    S->>S: проверка на пробега, срок = сега + дни по приоритет
    S->>DB: save(order) [NEW]
    S->>MS: findAllWithWorkload()
    MS-->>S: механици + активни поръчки
    S->>ST: selectMechanic(специализация, кандидати)
    ST-->>S: най-малко натовареният подходящ механик
    S->>S: order.mechanic = m, status = ASSIGNED
    S->>EP: OrderAssignedEvent
    EP->>NL: onAssigned()
    NL->>DB: Notification към механика
    S-->>C: поръчката
    C-->>R: redirect /orders/{id} + "разпределена към ..."
```

#### Sequence диаграма - изписване на част при недостатъчна наличност

```mermaid
sequenceDiagram
    actor M as Механик
    participant C as OrderWorkController
    participant W as OrderWorkService
    participant P as PartRepository
    participant EP as ApplicationEventPublisher
    participant NL as NotificationEventListener

    M->>C: POST /orders/{id}/parts (част, количество)
    C->>W: issuePart(orderId, partId, qty)
    W->>W: проверка - механикът на поръчката ли е, не е приключена
    W->>P: findById(partId)
    alt наличност >= количество
        W->>W: наличност -= qty, OrderPart с текущата цена, преизчисляване на сметката
        opt наличност <= минимум
            W->>EP: LowStockEvent
            EP->>NL: известие "ниска наличност" към рецепцията
        end
        W-->>C: ISSUED
    else недостатъчна наличност
        W->>EP: PartShortageEvent
        EP->>NL: известие "недостатъчна наличност" към рецепцията
        W->>W: статус = WAITING_PARTS
        W-->>C: SHORTAGE
    end
    C-->>M: съобщение на страницата
```

#### Sequence диаграма - AI предложение

```mermaid
sequenceDiagram
    actor U as Рецепционист / механик
    participant A as AiApiController
    participant D as DiagnosisAssistantService
    participant C as HttpSpecializationClassifier
    participant P as ai-service (Python)
    participant L as LlmDiagnosisProvider
    participant LC as LlmClient
    participant LLM as Езиков модел (Ollama/Groq)
    participant K as KeywordDiagnosisProvider

    U->>A: POST /api/ai/diagnose {описание, кола}
    A->>D: suggest(...)
    D->>D: зарежда данни за колата и частите в склада
    D->>C: classify(описание)
    C->>P: POST /suggest + X-Request-Id (общо до 1500 ms)
    alt отговор навреме
        P-->>C: специализация, увереност, версия
    else timeout / 503 / невалиден отговор
        C->>C: unavailable - без измислена стойност
    end
    C-->>D: SpecializationPrediction
    D->>L: suggest(request, catalog, специализация - ако увереността е поне 20%)
    L->>LC: chat(system prompt, описание + кола + части)
    LC->>LLM: POST /chat/completions (JSON режим)
    alt моделът отговори
        LLM-->>LC: JSON {causes, specialization, priority, ...}
        LC-->>L: текст
        L->>L: парсване, валидиране на enum-и, свързване на частите със склада
        L-->>D: DiagnosisSuggestion (source = llm)
    else грешка / timeout / невалиден отговор
        L--xD: изключение
        D->>K: suggest(request, catalog)
        K-->>D: DiagnosisSuggestion (source = fallback), специализация от обучения модел, ако го има
    end
    D->>D: запис в events.log
    D-->>A: предложение
    A-->>U: JSON - формата попълва специализация и приоритет
```

### 3.3 Концептуален модел на базата данни (ER диаграма, модел на Чен)

Правоъгълник = същност, ромб = връзка, овал = атрибут (подчертаният е ключ), върху линиите е кардиналността.

```mermaid
flowchart LR
    %% същности
    USER[ПОТРЕБИТЕЛ]
    MECH[ПРОФИЛ НА МЕХАНИК]
    CUST[КЛИЕНТ]
    CAR[АВТОМОБИЛ]
    ORD[РЕМОНТНА ПОРЪЧКА]
    PART[РЕЗЕРВНА ЧАСТ]
    SUP[ДОСТАВЧИК]
    NOTE[ИЗВЕСТИЕ]

    %% връзки
    R1{има профил}
    R2{притежава}
    R3{за}
    R4{изпълнява}
    R5{вложена в<br/>к-во, цена}
    R6{доставя<br/>к-во, цена, дата}
    R7{труд<br/>часове, ставка}
    R8{получава}
    R9{отнася се за}

    USER ---|1| R1 ---|1| MECH
    CUST ---|1| R2 ---|N| CAR
    CAR ---|1| R3 ---|N| ORD
    MECH ---|1| R4 ---|N| ORD
    ORD ---|M| R5 ---|N| PART
    SUP ---|M| R6 ---|N| PART
    MECH ---|M| R7 ---|N| ORD
    USER ---|1| R8 ---|N| NOTE
    NOTE ---|N| R9 ---|1| ORD

    %% атрибути
    u1([<u>username</u>]) --- USER
    u2([име]) --- USER
    u3([роля]) --- USER
    m1([специализация]) --- MECH
    m2([ставка]) --- MECH
    m3([капацитет]) --- MECH
    c1([<u>id</u>]) --- CUST
    c2([име, фамилия]) --- CUST
    c3([телефон]) --- CUST
    a1([<u>рег. номер</u>]) --- CAR
    a2([VIN]) --- CAR
    a3([марка, модел]) --- CAR
    a4([пробег]) --- CAR
    o1([<u>номер</u>]) --- ORD
    o2([описание]) --- ORD
    o3([приоритет]) --- ORD
    o4([статус]) --- ORD
    o5([срок]) --- ORD
    o6([диагностика]) --- ORD
    o7([сума]) --- ORD
    p1([<u>кат. номер</u>]) --- PART
    p2([наименование]) --- PART
    p3([цена]) --- PART
    p4([наличност]) --- PART
    s1([<u>име</u>]) --- SUP
    n1([тип]) --- NOTE
    n2([съобщение]) --- NOTE
```

Връзките M:N „вложена в“, „доставя“ и „труд“ се реализират в релационната схема като отделни таблици
(`order_part`, `part_delivery`, `labor_entry`) със собствени атрибути.

---

## 4. Реализация на системата

### 4.1 База данни - релационна схема

СУБД: **PostgreSQL 17**. Схемата се създава от Flyway миграции:

- `V1__init_schema.sql` - всички таблици, индекси и ограничения;
- `V2__ai_suggestion.sql` - колони за AI предложението към поръчката;
- `V3__version_defaults.sql` - `version` NOT NULL DEFAULT 0 (открито от интеграционен тест);
- `V4__prices_in_euro.sql` - превръща сумите от лева в евро по курс 1.95583;
- `V5__http_sessions.sql` - сесиите на влезлите потребители (служебни таблици на Spring Session, извън диаграмата);
- `V6__car_view.sql` - вид каросерия на колата, посочени проблемни части и код за личния линк на собственика.

```mermaid
erDiagram
    app_user ||--o| mechanic_profile : "user_id"
    customer ||--o{ car : "owner_id"
    car ||--o{ repair_order : "car_id"
    mechanic_profile ||--o{ repair_order : "mechanic_id"
    repair_order ||--o{ labor_entry : "order_id"
    repair_order ||--o{ order_part : "order_id"
    part ||--o{ order_part : "part_id"
    part ||--o{ part_delivery : "part_id"
    supplier ||--o{ part_delivery : "supplier_id"
    app_user ||--o{ notification : "recipient_id"
    repair_order ||--o{ notification : "order_id"
    part ||--o{ notification : "part_id"
```

**app_user** - потребители на системата

| Колона | Тип | Ограничения | Описание |
|---|---|---|---|
| id | BIGSERIAL | PK | |
| username | VARCHAR(50) | NOT NULL, UNIQUE | потребителско име |
| password_hash | VARCHAR(255) | NOT NULL | BCrypt хеш |
| full_name | VARCHAR(100) | NOT NULL | име и фамилия |
| email, phone | VARCHAR | | контакти |
| role | VARCHAR(20) | NOT NULL, CHECK (ADMIN, RECEPTIONIST, MECHANIC) | роля |
| enabled | BOOLEAN | NOT NULL, DEFAULT TRUE | активен акаунт |
| created_at | TIMESTAMP | NOT NULL | |

**mechanic_profile** - профил на механик

| Колона | Тип | Ограничения | Описание |
|---|---|---|---|
| id | BIGSERIAL | PK | |
| user_id | BIGINT | FK → app_user, UNIQUE | връзка 1:1 |
| specialization | VARCHAR(30) | NOT NULL | ENGINE, BRAKES, ... GENERAL |
| hourly_rate | NUMERIC(10,2) | NOT NULL, ≥ 0 | часова ставка |
| max_active_orders | INTEGER | NOT NULL, > 0 | капацитет |
| available | BOOLEAN | NOT NULL | на линия / отсъства |

**customer** - клиенти: `id`, `first_name`, `last_name`, `phone` (NOT NULL), `email`, `created_at`, `created_by` (FK → app_user).

**car** - автомобили

| Колона | Тип | Ограничения | Описание |
|---|---|---|---|
| id | BIGSERIAL | PK | |
| owner_id | BIGINT | FK → customer, NOT NULL | собственик |
| license_plate | VARCHAR(15) | NOT NULL, UNIQUE | без интервали, главни букви |
| vin | VARCHAR(17) | UNIQUE | |
| make, model | VARCHAR(50) | NOT NULL | марка, модел |
| production_year | INTEGER | | |
| engine_type | VARCHAR(30) | | |
| current_mileage | INTEGER | ≥ 0 | последен известен пробег |
| body_style | VARCHAR(20) | | вид каросерия за 3D изгледа; NULL - познава се по марката и модела |

**repair_order** - ремонтни поръчки

| Колона | Тип | Ограничения | Описание |
|---|---|---|---|
| id | BIGSERIAL | PK | номер на поръчката |
| car_id | BIGINT | FK → car, NOT NULL | |
| mechanic_id | BIGINT | FK → mechanic_profile | NULL докато не е разпределена |
| created_by | BIGINT | FK → app_user | приел поръчката |
| mileage | INTEGER | NOT NULL, ≥ 0 | пробег при приемане |
| problem_description | TEXT | NOT NULL | описание от клиента |
| diagnosis | TEXT | | диагностика на механика |
| priority | VARCHAR(20) | NOT NULL | LOW, NORMAL, HIGH, URGENT |
| status | VARCHAR(20) | NOT NULL, индекс | виж диаграмата на състоянията |
| required_specialization | VARCHAR(30) | NOT NULL | ползва се за разпределянето |
| created_at, due_date | TIMESTAMP | NOT NULL | приемане, краен срок |
| started_at, completed_at, delivered_at | TIMESTAMP | | моменти на смяна на статус |
| labor_total, parts_total, total_amount | NUMERIC(10,2) | NOT NULL | сметка |
| overdue_notified | BOOLEAN | NOT NULL | известието за просрочване е пратено |
| ai_suggestion, ai_suggested_at | TEXT, TIMESTAMP | | последно AI предложение |
| problem_zones | VARCHAR(500) | | посочените проблемни части, със запетаи; NULL - определят се от описанието |
| track_token | UUID | NOT NULL, UNIQUE | случаен код в личния линк на собственика |
| version | BIGINT | NOT NULL | оптимистично заключване |

**labor_entry** - извършен труд: `id`, `order_id` (FK, CASCADE), `mechanic_id` (FK), `description`, `hours` NUMERIC(6,2) > 0, `hourly_rate` NUMERIC(10,2), `created_at`.

**part** - резервни части: `id`, `part_number` UNIQUE, `name`, `manufacturer`, `unit_price` NUMERIC(10,2) ≥ 0, `quantity_in_stock` ≥ 0, `min_quantity` ≥ 0, `version`.

**supplier** - доставчици: `id`, `name` UNIQUE, `phone`, `email`.

**part_delivery** - приемане на части: `id`, `supplier_id` (FK), `part_id` (FK), `quantity` > 0, `unit_cost`, `delivered_at` (индекс), `received_by` (FK → app_user).

**order_part** - изписани части: `id`, `order_id` (FK, CASCADE), `part_id` (FK), `quantity` > 0, `unit_price` (цената към момента на изписване), `issued_at` (индекс), `issued_by`.

**notification** - известия: `id`, `type`, `message`, `recipient_id` (FK → app_user) **или** `recipient_role`, `order_id`, `part_id`, `is_read`, `created_at`. Индекси по (получател, прочетено).

### 4.2 Слой за работа с базата данни (JPA / Hibernate)

- **JPA обекти** (`model/`) с анотации `@Entity`, `@ManyToOne`, `@OneToMany(cascade, orphanRemoval)`; изброимите типове се пазят като текст (`@Enumerated(STRING)`).
- **Репозитории** - интерфейси, наследяващи `JpaRepository` (Repository pattern). Заявки чрез имена на методи (`findByUsername`), JPQL (`@Query`) и **Specifications** за динамичния филтър на поръчките (`OrderSpecifications`).
- **N+1 проблем** - решен с `join fetch` и `@EntityGraph` (поръчка + кола + собственик + механик с една заявка). `open-in-view` е изключен.
- **Справки** - агрегиращи JPQL заявки с `select new ...` към record-и (`ReportService`).
- **Оптимистично заключване** - `@Version` в `RepairOrder` и `Part`. При едновременна промяна вторият потребител получава съобщение „Някой друг промени данните“ вместо тихо презаписване.
- **Схема** - само чрез Flyway; Hibernate е с `ddl-auto=validate` и проверява при старт, че обектите съвпадат с таблиците.

### 4.3 Бизнес логика и графичен интерфейс

**Ключови правила**

- *Разпределяне* (`SpecializationWorkloadStrategy`): само механици на линия със свободен капацитет → първо с нужната специализация → ако няма, механик с обща специализация → най-нисък процент натоварване, после най-малко активни поръчки.
- *Статуси* (`OrderStatusPolicy`): механикът сменя само своите поръчки (започва, чака части, приключва); рецепционистът предава колата, отказва, връща за доработка; администраторът - всички позволени преходи. Поръчка не може да се приключи без диагностика и труд.
- *Сметка*: труд = Σ часове × ставката на механика към момента; части = Σ количество × цената към момента на изписване.
- *Склад*: наличността се променя само чрез доставка (+), изписване (-) и връщане (+). Не може да падне под 0.
- *Срок*: по приоритет - спешен 1 ден, висок 2, нормален 5, нисък 10 (или ръчно).

**Използвани шаблони за дизайн**

| Шаблон | Къде | Защо |
|---|---|---|
| MVC | `web/` + Thymeleaf | разделяне на изглед, контролер и модел |
| Layered architecture | целия проект | слабо свързани слоеве |
| Dependency Injection | всички услуги (през конструктор) | лесна подмяна и тестване с mock-ове |
| Repository | `repository/` | абстракция над достъпа до данни |
| Strategy | `AssignmentStrategy`, `DiagnosisProvider` | сменяем алгоритъм за разпределяне; LLM или резервен източник |
| Observer | Spring събития + `NotificationEventListener` | известията не са вградени в бизнес логиката |
| DTO | `api/dto`, `web/form` | API-то и формите не излагат JPA обектите |
| Specification | `OrderSpecifications` | динамични заявки по филтри |
| Template method / Scheduler | `OverdueOrderChecker` (`@Scheduled`) | периодична проверка |

**3D изглед на колата**

- *Модели*: шест каросерии - седан, хечбек, комби, джип, бус и спортна. Генерират се от `tools/car-model/build_body.py`
  (собствен скрипт, без чужди модели). Каросерията се познава по марката и модела (`BodyStyle`), а във формата за
  автомобил може да се избере и на ръка. Моделите са обобщени, не са точни копия на конкретни марки.
- *Рисуване*: `static/js/car3d.js` с библиотеката three.js. Механиката (двигател, спирачки, окачване, акумулатор и др.)
  се сглобява в браузъра и се наглася към размерите на каросерията. Проблемните части се виждат и през купето, но остават зад линиите му.
- *Кои части са проблемни* (`ProblemLocator`): първо посоченото от сервиза, после диагностиката, после описанието на
  клиента (ключови думи, отпред/отзад, ляво/дясно) и накрая специализацията на поръчката. При готова поръчка частите
  са в зелено. Частите по двойки
  (спирачки, окачване, гуми, полуоски, фарове, стопове, врати, калници, странични стъкла) са отделни за всяка страна:
  „износена предна лява накладка“ оцветява само нея, а „скърцат предните спирачки“ - и двете. Ако страната е само
  в описанието, тя допълва диагностиката. Лява и дясна са гледани от мястото на шофьора.
- *Страница за собственика*: линкът съдържа случаен 128-битов код (UUID). На страницата няма имена и телефони, търсачките не я
  индексират, а месец след предаването на колата линкът спира да работи.

**Страници на интерфейса** (32 страници и 3 общи фрагмента на Thymeleaf): вход; табло; служители; механици и „моят профил“;
клиенти, автомобили (с история); поръчки (списък с филтри, нова, детайли с AI, диагностика, труд, части, сметка,
бутони за статус, 3D изглед); страница за собственика; „моите поръчки“ за механика; склад, доставки, доставчици; известия; 4 справки с графика.

### 4.4 Модул за регистриране на събития (Log4j2)

Logback е изключен от всички стартери и е заменен с **Log4j2** (`spring-boot-starter-log4j2`).
Конфигурацията е в `src/main/resources/log4j2-spring.xml`:

- `logs/mechtech.log` - общ лог на приложението (ротация по ден и 10 MB);
- `logs/events.log` - отделен логър `SYSTEM_EVENTS` само за събития в системата (кой, какво, детайли).

`EventLogService` записва: вход/неуспешен вход, създаване на служители, клиенти, коли, части, доставчици;
създаване, разпределяне и смяна на статус на поръчки; диагностика, труд, изписване/връщане на части, недостиг;
известия към клиенти, просрочени поръчки, AI предложения.

Пример от `events.log`:

```
2026-11-29 17:43:47 | maria | ORDER_CREATED | #3 B1234AB приоритет HIGH, BRAKES
2026-11-29 17:43:47 | maria | ORDER_NOT_ASSIGNED | #3 няма свободен механик за BRAKES
2026-11-29 17:48:27 | ivan | PART_ISSUED | 2 бр. BP-001 -> #2, остават 1
2026-11-29 17:48:27 | ivan | PART_SHORTAGE | #2 иска 5 бр. BP-001, налични 1
2026-11-29 17:50:56 | system | ORDER_OVERDUE | #4
2026-11-29 19:58:02 | maria | AI_SUGGESTION | llm/llama3.1:8b -> BRAKES, HIGH, 6823 ms
```

### 4.5 API документация

REST API-то е под `/api/**`. Документацията се генерира автоматично от кода (springdoc-openapi):

- **Swagger UI** - `/swagger-ui.html` (може да се изпробва всеки метод с бутона *Authorize*);
- **OpenAPI 3 JSON** - `/v3/api-docs`.

Автентикация: HTTP Basic или сесия от браузъра. Грешките са в стандартен формат *Problem Details* (RFC 9457).

| Група | Методи |
|---|---|
| Ремонтни поръчки | `GET /api/orders` (филтри), `GET /api/orders/{id}`, `POST /api/orders`, `POST /api/orders/{id}/status`, `POST /api/orders/{id}/assign`, `POST /api/orders/{id}/auto-assign` |
| Номенклатури | `GET /api/customers`, `GET /api/cars`, `GET /api/cars/{id}/history`, `GET /api/parts`, `GET /api/mechanics` |
| Справки | `GET /api/reports/orders-by-status`, `/parts`, `/revenue`, `/revenue/daily`, `/mechanics` (параметри `from`, `to`) |
| Известия | `GET /api/notifications`, `GET /api/notifications/unread-count`, `POST /api/notifications/{id}/read` |
| AI | `POST /api/ai/diagnose`, `GET /api/ai/status` |

---

## 5. Функционалност с изкуствен интелект

### 5.1 Избран подход

**AI асистент за диагностика**, в който работят два модела с различни задачи:

| Модел | Задача | Защо |
|---|---|---|
| **Обучен класификатор** (Python, scikit-learn: TF-IDF + логистична регресия) | нужната **специализация** на механика, с увереност и версия | това е класификация в 8 класа - малък модел е по-точен, отговаря за милисекунди и качеството му се измерва |
| **Llama 3.1 8B** (Meta, отворен езиков модел) | вероятни причини, **приоритет**, очакван труд, части от склада, съвет | иска се свободен текст и общи знания за автомобили, за които няма данни за обучение |

Специализацията се ползва директно от автоматичното разпределяне към механик.

Класификаторът е обучен специално за проекта. TF-IDF работи върху **части от думи** (3-5 знака), защото в българския
думите се менят: „спирачка“, „спирачките“ и „спиране“ имат общи парчета. При Llama се използва *prompt engineering*
с JSON режим, без допълнително обучение.

### 5.2 Обработвани данни

| Вход | За кого | Източник |
|---|---|---|
| Описание на проблема | двата модела | въведено от рецепциониста / записано в поръчката |
| Марка, модел, година, двигател, пробег | Llama | таблица `car` / формата |
| Списък с части в склада (каталожен номер - име) | Llama | таблица `part` |

**Данни за обучение на класификатора.** 504 описания за обучение и 64 отделни за оценка, по равно за осемте класа.
Те са синтетични - написани за проекта, без лични данни. Преди всяко обучение се проверява, че няма празни и повторени
описания, липсващ или непознат клас и еднакъв текст в двете извадки.

**Изход.** Отговорите и на двата модела се валидират. Непозната специализация, липсваща версия или невалидна увереност
от класификатора се приемат като отказ. При Llama непознатите стойности се заменят с GENERAL/NORMAL, часовете се
ограничават до 0-40, а измислените каталожни номера се премахват. Предложението се записва към поръчката
(`ai_suggestion`) и в `events.log`. Към Python услугата се праща само описанието и то не се записва в логовете ѝ.

### 5.3 Начин на интеграция

- **Python услуга** (`ai-service`, порт 8000): `POST /suggest` и `GET /health`. Зарежда модела веднъж при старта, след като
  провери контролната му сума. Без модел връща 503.
- **Адаптер** (`HttpSpecializationClassifier`) - общ лимит 1500 ms за цялата заявка, без повторни опити.
- **Клиент към Llama** (`LlmClient`) през OpenAI-съвместимото `/chat/completions` API: **Ollama** локално
  (`llama3.1:8b`, без ключ) или **Groq** онлайн (`openai/gpt-oss-20b`). Онлайн не е Llama, защото през 2026 г. Groq я остави само за
  фирмени клиенти. Оценката в 5.4 е за локалната Llama, а онлайн моделът не е измерван отделно.
- **Поведение при отказ** - работата никога не спира заради AI:

  | Класификатор | Llama | Специализация | Причини и части |
  |---|---|---|---|
  | работи | работи | от класификатора (под 20% увереност - от Llama) | от Llama |
  | не работи | работи | от Llama | от Llama |
  | работи | не работи | от класификатора | типичните за специализацията |
  | не работи | не работи | по ключови думи | типичните за специализацията |

- **В интерфейса:** бутон **AI предложение** във формата „Нова поръчка“ и панел **AI асистент за диагностика** в страницата
  на поръчката. Вижда се кой е определил специализацията, коя версия и с каква увереност. Човекът може да я промени.
- **В API-то**: `POST /api/ai/diagnose`, `GET /api/ai/status`.

**Версии на модела.** Всяка версия е неизменяема папка `ai-service/artifacts/<версия>/` с модела, отчета от оценката и
метаданни: commit на кода, SHA-256 на данните, библиотеките и модела. `active.json` сочи активната. `activate.py` проверява
пакета и сменя версията с една операция; при проблем старата остава. Така се прави и връщане назад.

```mermaid
flowchart LR
    D[train.csv<br/>evaluation.csv] --> V{данните<br/>валидни?}
    V -- не --> X[BLOCK]
    V -- да --> T[обучение и оценка]
    T --> G{"macro-F1 поне 0.70<br/>и всички класове?"}
    G -- не --> X
    G -- да --> P[artifacts/vN<br/>неизменяема версия]
    P --> C{"SHA-256, класове,<br/>библиотеки?"}
    C -- не --> K[активната версия<br/>остава старата]
    C -- да --> A["active.json сочи vN"]
```

**Наблюдение.** Всяка заявка има номер, еднакъв в логовете на Spring и Python. Метриката
`mechtech.classifier.requests` (`/actuator/metrics`, само за администратор) брои успешните отговори, закъсненията и отказите.

### 5.4 Тестови резултати на AI функционалността

**Автоматични тестове.** 44 Java теста (парсване, резервни режими, поведение при бавна, спряна и повредена услуга срещу
истински локален HTTP сървър) и 38 Python теста (данни, праг, версии и връщане назад, API).

**Оценка на специализацията** - едни и същи 64 описания, които не участват в обучението:

| Начин | Верни | macro-F1 | Време |
|---|---|---|---|
| правила по ключови думи | 22 (34%) | 0.352 | под 1 ms |
| Llama 3.1 8B | 40 (63%) | 0.593 | средно 3,7 s |
| **обучен модел v1** | **51 (80%)** | **0.794** | p95 1,5 ms |
| обучен модел v2 (+ цели думи) | 51 (80%) | 0.785 | p95 2,3 ms |

Времето на обучения модел е само за предсказването, без HTTP. През цялата система заявката отне 7-38 ms.

| Клас | Precision | Recall | F1 | Recall на Llama | Примери |
|---|---|---|---|---|---|
| ENGINE | 0.88 | 0.88 | 0.88 | 1.00 | 8 |
| TRANSMISSION | 0.78 | 0.88 | 0.82 | 0.25 | 8 |
| ELECTRICAL | 0.67 | 0.75 | 0.71 | 1.00 | 8 |
| BRAKES | 0.80 | **0.50** | 0.62 | **0.12** | 8 |
| SUSPENSION | 0.70 | 0.88 | 0.78 | 0.62 | 8 |
| AIR_CONDITIONING | 1.00 | 0.88 | 0.93 | 0.62 | 8 |
| BODYWORK | 0.62 | 0.62 | 0.62 | 0.62 | 8 |
| GENERAL | 1.00 | 1.00 | 1.00 | 0.75 | 8 |

**Какво показаха измерванията:**

- **Изтичане на данни.** Първата оценка беше 0.97, но cross-validation даваше 0.69. Причината: оценъчните описания бяха
  перифрази на обучаващите. Заменени са с други ситуации и резултатът падна на 0.63 - под прага. След разширяване само
  на обучаващите данни (от 264 на 504) оценката е 0.79, а cross-validation - 0.82.
- **Прагът спря модел.** Вариантът само с цели думи получи 0.697 и не беше публикуван.
- **Границата за увереност.** Първо беше 50%, а под нея решаваше Llama. Измерването показа, че така верните падат
  от 51 на 47, затова границата е 20%.
- **Противоречие между моделите.** При „стоповете не светят“ класификаторът вярно избра електрика, а Llama предложи
  спирачни части. Затова определената специализация вече се подава на Llama и тя търси причини само в нея.
- **Слабо място са спирачките:** половината описания без думата „спирачки“ се пропускат. Затова предложението е помощ,
  а решението е на човека.

**Ограничения.** 8 примера на клас са малко, а данните за обучение и оценка са от един автор, така че 0.79 вероятно е леко
оптимистично. Границата от 20% е избрана по същата извадка. За реална работа трябват истински описания с проверена от механик
специализация. Подробности: [MODEL_CARD.md](../ai-service/MODEL_CARD.md).

**По-ранна оценка само на Llama** (преди обучения модел) - 12 типични описания, по едно-две за всяка специализация
(скрипт `docs/ai-evaluation/evaluate.py`, Llama 3.1 8B през Ollama, NVIDIA RTX 4060 Ti):

| Описание | Очаквано | Предложено | Приоритет | Време (ms) | Вярно |
|---|---|---|---|---|---|
| Скърцат спирачките отпред и колата дърпа надясно при спиране | BRAKES | BRAKES | HIGH | 7329 | да |
| Педалът на спирачката потъва и вибрира при натискане | BRAKES | BRAKES | HIGH | 7528 | да |
| Двигателят чука на студено и пуши син дим от ауспуха | ENGINE | ENGINE | HIGH | 7788 | да |
| Свети check engine, колата губи мощност и работи неравномерно | ENGINE | ENGINE | HIGH | 6722 | да |
| Колата не пали сутрин, стартерът цъка, лампите примигват | ELECTRICAL | ELECTRICAL | HIGH | 6722 | да |
| Не светят задните стопове и мигачите работят много бързо | ELECTRICAL | BRAKES | HIGH | 7297 | не |
| Трудно влиза първа и задна скорост, съединителят хваща високо | TRANSMISSION | TRANSMISSION | HIGH | 8774 | да |
| Трака отпред на неравности и воланът тресе над 100 км/ч | SUSPENSION | SUSPENSION | HIGH | 5818 | да |
| Климатикът духа топъл въздух, а преди беше студен | AIR_CONDITIONING | AIR_CONDITIONING | LOW | 5472 | да |
| Парното не топли, а вентилаторът работи | AIR_CONDITIONING | AIR_CONDITIONING | LOW | 8572 | да |
| Вдлъбнатина на задната лява врата след удар на паркинг | BODYWORK | BODYWORK | LOW | 7873 | да |
| Годишно обслужване - смяна на масло и филтри | GENERAL | GENERAL | LOW | 5648 | да |

**Резултат:** вярна специализация в **11 от 12 случая (91%)**, средно време **7,1 s**, всички 12 отговора са от модела.

**Наблюдения:**

- Единствената грешка е логична. „Стопове“ звучи като „спирачки“, затова моделът е избрал спирачна система
  вместо електрика. Рецепционистът вижда предложението и може да го коригира.
- Първа версия на prompt-а класифицираше климатика като „електрика“ и измисляше каталожни номера. След описанието
  на всяка специализация с българското ѝ име и изричната забрана за измислени номера това изчезна.
- Малкият модел (8B) понякога пише неточен български в причините. Моделът се сменя само с
  `AI_MODEL`, без промяна в кода.
- Затова предложението е помощ за човека, а не автоматично решение. Окончателната диагностика въвежда механикът.

---

## 6. Тестови резултати

Тестовете се пускат с `.\mvnw.cmd verify`. Последно изпълнение: **196 теста, 0 неуспешни**.
Python тестовете (`python -m pytest` в `ai-service`): **38 теста, 0 неуспешни**.

### 6.1 JUnit тестове (unit)

Изпълняват се без база и без Spring контекст. Зависимостите са подменени с Mockito, а часовникът е фиксиран.

| Клас | Тестове | Какво проверява |
|---|---|---|
| `SpecializationWorkloadStrategyTest` | 6 | избор по специализация, най-малко натоварен, пълен капацитет, отсъстващ, резервен общ механик |
| `OrderStatusPolicyTest` | 13 | позволени преходи; права на механик, рецепционист, администратор |
| `OrderServiceTest` | 8 | срок по приоритет, проверка на пробега, авт. разпределяне и събития, приключване без диагностика/труд, капацитет |
| `OrderWorkServiceTest` | 8 | изписване и наличност, ниска наличност, недостиг → „чака части“, ставка на механика, връщане, права |
| `RepairOrderTest` | 4 | сметка труд + части, закръгляне, просрочване, ниска наличност |
| `KeywordDiagnosisProviderTest` | 12 | класификация по ключови думи за всяка специализация, приоритет |
| `LlmDiagnosisProviderTest` | 7 | парсване на отговора на модела, грешни стойности, prompt |
| `PartMatcherTest` | 5 | свързване на частите със склада, премахване на измислени номера |
| `DiagnosisAssistantServiceTest` | 6 | кой модел определя специализацията, резервен режим, изключен AI |
| `HttpSpecializationClassifierTest` | 14 | договор с Python услугата, лимит на времето (и при отговор на части), 503, невалиден отговор, метрики |
| `ProblemLocatorTest` | 46 | кои части се откриват в 41 описания, само посочената страна, допълване на диагностиката от описанието, предимство на посоченото от сервиза, резервно определяне по специализация |
| `BodyStyleTest` | 26 | каросерия по марка и модел, избор на ръка, за всяка каросерия има 3D модел |

### 6.2 Интеграционни тестове

Пускат цялото приложение срещу **истинска PostgreSQL 17 в Docker** (Testcontainers) с всички Flyway миграции.

| Клас | Тестове | Какво проверява |
|---|---|---|
| `MechTechApplicationTests` | 2 | стартиране, миграции, схемата съвпада с JPA модела, създаден администратор |
| `RepairWorkflowIntegrationTest` | 4 | целия процес служители → клиент → склад → поръчка → работа → приключване → предаване → известия → справки; недостиг на части; капацитет |
| `OverdueAndLockingIntegrationTest` | 3 | известие за просрочена поръчка само веднъж; приключените не са просрочени; оптимистично заключване при едновременна промяна |
| `EuroMigrationIntegrationTest` | 1 | миграция V4 върху база с данни в лева: цени, ставки, общи суми, текст на известията |
| `DemoDataSeederIntegrationTest` | 2 | четири копия, пуснати заедно, зареждат данните само веднъж; примерните данни се добавят веднъж до съществуващите; наличност = доставено - изписано; суми и дати са коректни |

### 6.3 Функционални тестове

HTTP заявки към приложението (MockMvc) с истинската сигурност и база.

| Група | Тестове | Какво проверява |
|---|---|---|
| Вход | 5 | пренасочване към вход, публична страница за вход, успешен и неуспешен вход, сесията е в базата |
| Достъп по роли | 3 | механик няма достъп до админ/справки/клиенти; рецепционист вижда справки; механикът отива към своите поръчки |
| Форми | 4 | регистрация на клиент, грешки при валидация, отказ без CSRF токен, админ създава механик |
| Страници | 2 | менюто според ролята и отбелязан текущ раздел; страниците се отварят, сумите са в евро, пътят на поръчката е верен при всеки статус |
| 3D изглед | 7 | проблемните части и каросерията на страницата, механикът вижда и отбелязва само своите поръчки, приключена поръчка не се променя, личният линк работи без вход и без лични данни, грешен и изтекъл линк |
| REST API | 8 | метрики само за администратор, номер на заявката, 401 без вход, Basic auth и роли, създаване на поръчка (201 + разпределена), грешки като JSON (400/404), AI резервен режим, публична API документация |

### 6.4 E2E тест и CI

`e2e/check.py` проверява цялата система в Docker (Spring, PostgreSQL, Python модел) през REST API: предложение от обучения
модел, че то не създава поръчка, и създаване на поръчка. После Python услугата се спира и същите стъпки минават пак.
Измерено локално: 1578 ms при спряна услуга и връщане към нормална работа без рестарт на Spring.

GitHub Actions (`.github/workflows/ci.yml`) пуска при всеки push Java тестовете и обучението с проверка на прага,
а E2E - само ако двете са минали.

### 6.5 Грешки, открити от тестовете

1. Анонимна заявка без `Accept: text/html` получаваше 401 вместо пренасочване към входа, защото HTTP Basic и формата
   за вход се „конкурираха“. Оправено с изрични входни точки: `/api/**` → 401, всичко останало → `/login`.
2. Поръчка, вкарана директно в базата, имаше `version = NULL` и Hibernate не можеше да я обнови. Оправено с миграция
   `V3` (`NOT NULL DEFAULT 0`).

Още една грешка се видя чак в логовете на Vercel: при първото пускане тръгнаха няколко копия едновременно и всички
опитаха да заредят началните данни. Базата допусна само едното. Сега копията се изчакват с ключалка в PostgreSQL
(`StartupLock`) и има тест, който възпроизвежда случая.

---

## 7. Стартиране и внедряване

Локално (нужни са само Java 21 и Docker):

```powershell
docker compose up -d
```

```powershell
.\mvnw.cmd spring-boot:run
```

Първата команда пуска базата и Python услугата с обучения модел.

Отваря се http://localhost:8080 (`admin` / `admin123`). За AI: `ollama pull llama3.1:8b`.
Подробности - в [README.md](../README.md).

**Примерни данни.** `DemoDataSeeder` добавя служители, 8 клиенти, 9 автомобила, склад и 18 поръчки за последните два
месеца. Минава през същите услуги като интерфейса, затова сумите, наличностите и известията са верни. При празна база
се включва с `DEMO_DATA=true`. С `DEMO_DATA_APPEND=true` данните се добавят и към база, в която вече има записи, но само веднъж.

**Онлайн:** https://mechtech-chi.vercel.app - същият Docker образ във **Vercel**, база в **Neon** (PostgreSQL), AI през **Groq**. Стъпките са в
[DEPLOY.md](../DEPLOY.md). Vercel спира приложението след 5 минути без посещения и може да пусне няколко копия, затова:

- сесиите се пазят в базата (Spring Session JDBC), така че никой не излиза от профила си, когато приложението спре;
- образът съдържа готов архив на класовете (CDS). При 1 процесор и 2 GB памет, измерено локално, стартът падна от 18 на около 7 секунди, а във Vercel е 9 - 10 секунди;
- проверката за просрочени поръчки работи, докато приложението е будно - първата е 30 секунди след стартирането;
- обученият модел е само в локалната версия, а онлайн специализацията идва от езиковия модел.

---

## 8. План и история на разработката

Планът с обхват, етапи по седмици, екип и рискове е в [development-plan.md](development-plan.md).

Проектът е разработен на етапи, като всеки етап е отделен commit в GitHub с описание.

| № | Етап | Резултат |
|---|---|---|
| 1 | Основа на проекта | Spring Boot 4, Maven Wrapper, PostgreSQL в Docker, Log4j2 |
| 2 | Модел на данните | 11 таблици, JPA обекти, репозитории, Flyway миграция |
| 3 | Вход и роли | Spring Security, служители, профили на механици |
| 4 | Клиенти и автомобили | регистрация и търсене |
| 5 | Ремонтни поръчки | създаване, статуси, автоматично разпределяне, история на кола |
| 6 | Склад и работа по поръчка | диагностика, труд, части, доставки, сметка |
| 7 | Известия | готов автомобил, недостиг/ниска наличност, просрочени поръчки |
| 8 | Справки | 4 справки по период, табло, графика |
| 9 | AI асистент | Llama 3.1 през Ollama/Groq + резервен режим |
| 10 | REST API | JSON API + Swagger документация |
| 11 | Тестове | 91 теста - unit, интеграционни, функционални |
| 12 | Внедряване | Dockerfile, prod профил, демо данни |
| 13 | Документация | този документ, UML и ER диаграми, оценка на AI |
| 14 | Обучен модел | Python услуга, данни, обучение, версии, праг за качество |
| 15 | CI и наблюдение | GitHub Actions, E2E, метрики, номер на заявката |
| 16 | Евро и нов изглед | миграция на сумите, метална тема, анимации, по-кратко меню |
| 17 | Примерни данни и Vercel | двумесечна история, сесии в базата, по-бърз старт |
| 18 | 3D кола и нов дизайн | шест модела, проблемните части в червено, линк за собственика, ново табло |

Обем: около 6 800 реда Java код в `src/main` и 2 070 реда тестове; 32 страници; 6 миграции на базата.

---

## 9. Ръководство за потребителя

Снимките са с примерните данни.

### 9.1 Табло

След вход администраторът и рецепционистът виждат местата по механици (свободни, заети, просрочени), колата, която най-много
чака внимание, с проблемната част в червено, графика на поръчките, какво чака действие и приходите за последните 30 дни.
При избор на поръчка от местата или от графика се показва нейната кола. Механикът влиза направо в своите поръчки.

![Табло](images/dashboard.jpg)

### 9.2 Приемане на автомобил

1. **Още → Клиенти**: регистрира се клиентът и автомобилът му.
2. **Нова поръчка**: избира се автомобилът, въвеждат се пробегът и описанието на проблема.
3. **AI предложение** (по желание): попълва специализацията и приоритета и показва вероятни причини и части от склада.
   Рецепционистът може да промени всичко, преди да запише.
4. При включено автоматично разпределяне поръчката отива при свободен механик с нужната специализация.

![Нова поръчка с AI предложение](images/new-order-ai.jpg)

### 9.3 Проследяване на поръчките

Списъкът се филтрира по статус, механик и дата. Просрочените поръчки са оцветени в червено.

![Списък с поръчки](images/orders.jpg)

### 9.4 Работа на механика

Механикът отваря поръчката, записва диагностика, труд и вложени части и сменя статуса. Сметката се преизчислява сама.
Когато част липсва, поръчката минава в „Чака части“, а рецепцията получава известие. След приключване рецепционистът
отбелязва, че колата е предадена.

![Детайли на поръчка](images/order-details.jpg)

### 9.5 Проблемът в 3D

От поръчката се отваря **Виж колата в 3D**. Проблемната част е в червено (в зелено, когато е ремонтирана). Моделът се върти с
мишката или с пръст, превключва се между чертеж и цветен изглед, може да стане прозрачен и да се разглоби с плъзгача.
Ако частта не е точна, се цъка върху правилната в модела или се отмята в списъка и се записва.

![3D изглед - чертеж](images/car-3d.jpg)

![3D изглед - цветен и разглобен](images/car-3d-exploded.jpg)

Рецепционистът копира личния линк и го изпраща на собственика. Той вижда колата си, проблема, диагностиката и докъде е
стигнал ремонтът, без да влиза в системата.

![Страницата на собственика](images/owner-page.jpg)

### 9.6 Механици

Администраторът вижда натоварването на всеки механик и променя специализация, ставка и максимален брой поръчки.

![Механици](images/mechanics.jpg)

### 9.7 Справки

Четирите справки са за произволен период: поръчки, история на автомобил, части, приходи и натовареност.

![Справка за приходите](images/revenue.jpg)
