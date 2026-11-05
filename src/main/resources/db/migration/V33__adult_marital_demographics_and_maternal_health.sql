-- Migration: V33__adult_marital_demographics_and_maternal_health.sql
-- Description: Creates adult marital status & family demographics table and decoupled maternal antenatal care table

-- 1. Adult Family & Marital Demographics (citizen_profile schema)
CREATE TABLE IF NOT EXISTS citizen_profile.adult_family_profiles (
    id BIGSERIAL PRIMARY KEY,
    citizen_code VARCHAR(50) NOT NULL UNIQUE,
    gender VARCHAR(20) NOT NULL, -- MALE, FEMALE
    marital_status VARCHAR(30) NOT NULL, -- SINGLE, MARRIED, DIVORCED, WIDOWED
    number_of_wives INTEGER, -- For married males (minimum 1, aggregate demographic count)
    has_children BOOLEAN DEFAULT FALSE,
    number_of_children INTEGER DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_adult_family_profiles_code ON citizen_profile.adult_family_profiles(citizen_code);

-- 2. Maternal Health & Antenatal Care (health schema)
-- Strictly decoupled from marital status: single, married, widowed, or divorced females have equal access
CREATE TABLE IF NOT EXISTS health.maternal_health_profiles (
    id BIGSERIAL PRIMARY KEY,
    citizen_code VARCHAR(50) NOT NULL UNIQUE,
    is_pregnant BOOLEAN NOT NULL DEFAULT FALSE,
    has_started_antenatal BOOLEAN,
    antenatal_hospital_name VARCHAR(255),
    estimated_due_date DATE,
    trimester INTEGER CHECK (trimester IN (1, 2, 3)),
    high_risk_pregnancy_flag BOOLEAN DEFAULT FALSE,
    anc_visits_count INTEGER DEFAULT 0,
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_maternal_health_profiles_code ON health.maternal_health_profiles(citizen_code);

