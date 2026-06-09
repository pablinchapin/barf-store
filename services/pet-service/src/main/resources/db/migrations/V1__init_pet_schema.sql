-- ============================================================
-- pet-service schema
-- V1: pets, weight_history
-- ============================================================

CREATE SCHEMA IF NOT EXISTS pet;

-- ── Enums ────────────────────────────────────────────────────

CREATE TYPE pet.species AS ENUM (
    'DOG',
    'CAT',
    'BIRD',
    'FISH',
    'LIZARD'
);

CREATE TYPE pet.activity_level AS ENUM (
    'SEDENTARY',
    'LOW',
    'MODERATE',
    'HIGH',
    'VERY_HIGH'
);

CREATE TYPE pet.life_stage AS ENUM (
    'PUPPY',
    'KITTEN',
    'JUVENILE',
    'ADULT',
    'SENIOR'
);

CREATE TYPE pet.breed_size AS ENUM (
    'TOY',
    'SMALL',
    'MEDIUM',
    'LARGE',
    'GIANT',
    'NOT_APPLICABLE'
);

-- ── pets ─────────────────────────────────────────────────────

CREATE TABLE pet.pets (
                          id                  BIGSERIAL       PRIMARY KEY,
                          customer_id         BIGINT          NOT NULL,
                          name                VARCHAR(100)    NOT NULL,
                          species             pet.species     NOT NULL,
                          breed               VARCHAR(100),
                          birthdate           DATE,
                          current_weight_kg   NUMERIC(6,3)    NOT NULL CHECK (current_weight_kg > 0),
                          target_weight_kg    NUMERIC(6,3)            CHECK (target_weight_kg > 0),
                          activity_level      pet.activity_level NOT NULL DEFAULT 'MODERATE',
                          sterilized          BOOLEAN         NOT NULL DEFAULT FALSE,
                          life_stage          pet.life_stage  NOT NULL,
                          breed_size          pet.breed_size  NOT NULL DEFAULT 'NOT_APPLICABLE',
                          notes               TEXT,
                          active              BOOLEAN         NOT NULL DEFAULT TRUE,
                          created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
                          updated_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_pets_customer_id ON pet.pets (customer_id);
CREATE INDEX idx_pets_species     ON pet.pets (species);
CREATE INDEX idx_pets_active      ON pet.pets (active);

-- ── weight_history ───────────────────────────────────────────

CREATE TABLE pet.weight_history (
                                    id              BIGSERIAL       PRIMARY KEY,
                                    pet_id          BIGINT          NOT NULL REFERENCES pet.pets (id) ON DELETE CASCADE,
                                    weight_kg       NUMERIC(6,3)    NOT NULL CHECK (weight_kg > 0),
                                    measured_at     DATE            NOT NULL DEFAULT CURRENT_DATE,
                                    notes           VARCHAR(255),
                                    created_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_weight_history_pet_id      ON pet.weight_history (pet_id);
CREATE INDEX idx_weight_history_measured_at ON pet.weight_history (pet_id, measured_at DESC);

-- ── updated_at trigger ───────────────────────────────────────

CREATE OR REPLACE FUNCTION pet.update_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_pets_updated_at
    BEFORE UPDATE ON pet.pets
    FOR EACH ROW EXECUTE FUNCTION pet.update_updated_at();