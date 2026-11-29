-- =========================================================
-- MechTech - начална схема на базата данни
-- =========================================================

CREATE TABLE app_user (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(100),
    phone         VARCHAR(30),
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN', 'RECEPTIONIST', 'MECHANIC')),
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE mechanic_profile (
    id                BIGSERIAL PRIMARY KEY,
    user_id           BIGINT         NOT NULL UNIQUE REFERENCES app_user (id) ON DELETE CASCADE,
    specialization    VARCHAR(30)    NOT NULL,
    hourly_rate       NUMERIC(10, 2) NOT NULL CHECK (hourly_rate >= 0),
    max_active_orders INTEGER        NOT NULL DEFAULT 3 CHECK (max_active_orders > 0),
    available         BOOLEAN        NOT NULL DEFAULT TRUE
);

CREATE TABLE customer (
    id         BIGSERIAL PRIMARY KEY,
    first_name VARCHAR(50)  NOT NULL,
    last_name  VARCHAR(50)  NOT NULL,
    phone      VARCHAR(30)  NOT NULL,
    email      VARCHAR(100),
    created_at TIMESTAMP    NOT NULL DEFAULT now(),
    created_by BIGINT REFERENCES app_user (id)
);

CREATE TABLE car (
    id              BIGSERIAL PRIMARY KEY,
    owner_id        BIGINT      NOT NULL REFERENCES customer (id),
    license_plate   VARCHAR(15) NOT NULL UNIQUE,
    vin             VARCHAR(17) UNIQUE,
    make            VARCHAR(50) NOT NULL,
    model           VARCHAR(50) NOT NULL,
    production_year INTEGER,
    engine_type     VARCHAR(30),
    current_mileage INTEGER CHECK (current_mileage >= 0)
);

CREATE TABLE repair_order (
    id                      BIGSERIAL PRIMARY KEY,
    car_id                  BIGINT         NOT NULL REFERENCES car (id),
    mechanic_id             BIGINT REFERENCES mechanic_profile (id),
    created_by              BIGINT REFERENCES app_user (id),
    mileage                 INTEGER        NOT NULL CHECK (mileage >= 0),
    problem_description     TEXT           NOT NULL,
    diagnosis               TEXT,
    priority                VARCHAR(20)    NOT NULL,
    status                  VARCHAR(20)    NOT NULL,
    required_specialization VARCHAR(30)    NOT NULL,
    created_at              TIMESTAMP      NOT NULL DEFAULT now(),
    due_date                TIMESTAMP      NOT NULL,
    started_at              TIMESTAMP,
    completed_at            TIMESTAMP,
    delivered_at            TIMESTAMP,
    labor_total             NUMERIC(10, 2) NOT NULL DEFAULT 0,
    parts_total             NUMERIC(10, 2) NOT NULL DEFAULT 0,
    total_amount            NUMERIC(10, 2) NOT NULL DEFAULT 0,
    overdue_notified        BOOLEAN        NOT NULL DEFAULT FALSE,
    version                 BIGINT
);

CREATE INDEX idx_repair_order_status ON repair_order (status);
CREATE INDEX idx_repair_order_car ON repair_order (car_id);
CREATE INDEX idx_repair_order_mechanic ON repair_order (mechanic_id);
CREATE INDEX idx_repair_order_created_at ON repair_order (created_at);

CREATE TABLE labor_entry (
    id          BIGSERIAL PRIMARY KEY,
    order_id    BIGINT         NOT NULL REFERENCES repair_order (id) ON DELETE CASCADE,
    mechanic_id BIGINT REFERENCES mechanic_profile (id),
    description VARCHAR(255)   NOT NULL,
    hours       NUMERIC(6, 2)  NOT NULL CHECK (hours > 0),
    hourly_rate NUMERIC(10, 2) NOT NULL CHECK (hourly_rate >= 0),
    created_at  TIMESTAMP      NOT NULL DEFAULT now()
);

CREATE TABLE part (
    id                BIGSERIAL PRIMARY KEY,
    part_number       VARCHAR(50)    NOT NULL UNIQUE,
    name              VARCHAR(150)   NOT NULL,
    manufacturer      VARCHAR(80),
    unit_price        NUMERIC(10, 2) NOT NULL CHECK (unit_price >= 0),
    quantity_in_stock INTEGER        NOT NULL DEFAULT 0 CHECK (quantity_in_stock >= 0),
    min_quantity      INTEGER        NOT NULL DEFAULT 0 CHECK (min_quantity >= 0),
    version           BIGINT
);

CREATE TABLE supplier (
    id    BIGSERIAL PRIMARY KEY,
    name  VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(30),
    email VARCHAR(100)
);

CREATE TABLE part_delivery (
    id           BIGSERIAL PRIMARY KEY,
    supplier_id  BIGINT         NOT NULL REFERENCES supplier (id),
    part_id      BIGINT         NOT NULL REFERENCES part (id),
    quantity     INTEGER        NOT NULL CHECK (quantity > 0),
    unit_cost    NUMERIC(10, 2) NOT NULL CHECK (unit_cost >= 0),
    delivered_at TIMESTAMP      NOT NULL DEFAULT now(),
    received_by  BIGINT REFERENCES app_user (id)
);

CREATE INDEX idx_part_delivery_date ON part_delivery (delivered_at);

CREATE TABLE order_part (
    id         BIGSERIAL PRIMARY KEY,
    order_id   BIGINT         NOT NULL REFERENCES repair_order (id) ON DELETE CASCADE,
    part_id    BIGINT         NOT NULL REFERENCES part (id),
    quantity   INTEGER        NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(10, 2) NOT NULL CHECK (unit_price >= 0),
    issued_at  TIMESTAMP      NOT NULL DEFAULT now(),
    issued_by  BIGINT REFERENCES app_user (id)
);

CREATE INDEX idx_order_part_issued_at ON order_part (issued_at);

CREATE TABLE notification (
    id             BIGSERIAL PRIMARY KEY,
    type           VARCHAR(30)  NOT NULL,
    message        VARCHAR(500) NOT NULL,
    recipient_id   BIGINT REFERENCES app_user (id) ON DELETE CASCADE,
    recipient_role VARCHAR(20),
    order_id       BIGINT REFERENCES repair_order (id) ON DELETE CASCADE,
    part_id        BIGINT REFERENCES part (id) ON DELETE CASCADE,
    is_read        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_notification_recipient ON notification (recipient_id, is_read);
CREATE INDEX idx_notification_role ON notification (recipient_role, is_read);
