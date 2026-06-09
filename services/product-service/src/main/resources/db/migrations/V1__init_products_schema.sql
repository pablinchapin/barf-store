-- V1__init_products_schema.sql
-- product-service · products_db

CREATE TABLE animal_types (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(50)  NOT NULL,
    slug       VARCHAR(50)  NOT NULL UNIQUE,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE categories (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(100) NOT NULL,
    slug           VARCHAR(100) NOT NULL UNIQUE,
    animal_type_id BIGINT       NOT NULL REFERENCES animal_types(id),
    description    TEXT,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE products (
    id           BIGSERIAL PRIMARY KEY,
    name         VARCHAR(200)   NOT NULL,
    slug         VARCHAR(200)   NOT NULL UNIQUE,
    description  TEXT,
    category_id  BIGINT         NOT NULL REFERENCES categories(id),
    price        NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
    weight_grams INTEGER        NOT NULL CHECK (weight_grams > 0),
    image_url    VARCHAR(500),
    active       BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE TABLE inventory (
    id                  BIGSERIAL PRIMARY KEY,
    product_id          BIGINT  NOT NULL UNIQUE REFERENCES products(id),
    quantity            INTEGER NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    reserved            INTEGER NOT NULL DEFAULT 0 CHECK (reserved >= 0),
    low_stock_threshold INTEGER NOT NULL DEFAULT 5,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Seed: animal types
INSERT INTO animal_types (name, slug) VALUES
    ('Dog',    'dog'),
    ('Cat',    'cat'),
    ('Fish',   'fish'),
    ('Lizard', 'lizard'),
    ('Bird',   'bird');

-- Indexes
CREATE INDEX idx_products_category_id    ON products(category_id);
CREATE INDEX idx_categories_animal_type  ON categories(animal_type_id);
CREATE INDEX idx_products_active         ON products(active);
