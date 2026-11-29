-- CHANGE: V1 creates the 5 required tables; no domain values are hardcoded in Java code
-- users: credentials + role (USER/ADMIN) + hashed refresh token (single active session per user)
CREATE TABLE users (
    id                      BIGSERIAL PRIMARY KEY,
    name                    VARCHAR(100)  NOT NULL,
    email                   VARCHAR(150)  NOT NULL UNIQUE,
    phone                   VARCHAR(15),
    password_hash           VARCHAR(100)  NOT NULL,
    role                    VARCHAR(20)   NOT NULL DEFAULT 'USER',
    refresh_token_hash      VARCHAR(64),
    refresh_token_expires_at TIMESTAMPTZ,
    created_at              TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_user_refresh_hash ON users (refresh_token_hash);

-- plans: dynamic session plans ("8 sessions in 30 days") priced in INR, admin-managed
CREATE TABLE plans (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(120)  NOT NULL UNIQUE,
    description    VARCHAR(500),
    session_count  INT           NOT NULL CHECK (session_count > 0),
    validity_days  INT           NOT NULL CHECK (validity_days > 0),
    price_inr      NUMERIC(10,2) NOT NULL CHECK (price_inr >= 0),
    badge          VARCHAR(60),
    active         BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- schedules: recurring weekly class slots (ISO day: 1=Mon ... 7=Sun)
CREATE TABLE schedules (
    id               BIGSERIAL PRIMARY KEY,
    class_type       VARCHAR(120) NOT NULL,
    trainer_name     VARCHAR(120) NOT NULL,
    day_of_week      INT          NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    start_time       TIME         NOT NULL,
    duration_minutes INT          NOT NULL DEFAULT 60 CHECK (duration_minutes > 0),
    capacity         INT          NOT NULL CHECK (capacity > 0),
    active           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- user_plan_credits: a purchased plan instance; remaining sessions + expiry tracked here
CREATE TABLE user_plan_credits (
    id                 BIGSERIAL PRIMARY KEY,
    user_id            BIGINT        NOT NULL REFERENCES users(id),
    plan_id            BIGINT        NOT NULL REFERENCES plans(id),
    total_sessions     INT           NOT NULL CHECK (total_sessions > 0),
    remaining_sessions INT           NOT NULL CHECK (remaining_sessions >= 0),
    price_paid         NUMERIC(10,2) NOT NULL,
    status             VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    purchased_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    expires_at         DATE          NOT NULL,
    created_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_credits_user_status ON user_plan_credits (user_id, status);

-- bookings: one row per member per schedule slot per date; credit_id tracks which bundle funded it
CREATE TABLE bookings (
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT      NOT NULL REFERENCES users(id),
    schedule_id   BIGINT      NOT NULL REFERENCES schedules(id),
    credit_id     BIGINT      REFERENCES user_plan_credits(id),
    booking_date  DATE        NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'BOOKED', -- BOOKED | CANCELLED
    cancelled_at  TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- CHANGE: partial unique index blocks double-booking the same slot while allowing rebooking after cancel
CREATE UNIQUE INDEX uq_booking_active ON bookings (user_id, schedule_id, booking_date) WHERE status = 'BOOKED';
-- CHANGE: covering index for the capacity check (hot path on booking)
CREATE INDEX idx_booking_slot ON bookings (schedule_id, booking_date) WHERE status = 'BOOKED';
CREATE INDEX idx_booking_user ON bookings (user_id, booking_date);
