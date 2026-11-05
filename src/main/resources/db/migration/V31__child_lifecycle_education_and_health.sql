-- Migration: V31__child_lifecycle_education_and_health.sql
-- Child academic enrollment, 3-term result tracking, pediatric immunizations, clinic encounters, and minor vocational trade

CREATE TABLE IF NOT EXISTS education.child_academic_profiles (
    id BIGSERIAL PRIMARY KEY,
    citizen_code VARCHAR(30) UNIQUE NOT NULL,
    school_name VARCHAR(255) NOT NULL,
    enrollment_date DATE NOT NULL,
    current_class VARCHAR(30) NOT NULL,
    current_term INTEGER NOT NULL DEFAULT 1 CHECK (current_term IN (1, 2, 3)),
    academic_session VARCHAR(20) NOT NULL,
    school_state VARCHAR(100),
    school_lga VARCHAR(100),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS education.child_term_results (
    id BIGSERIAL PRIMARY KEY,
    citizen_code VARCHAR(30) NOT NULL,
    academic_session VARCHAR(20) NOT NULL,
    class_grade VARCHAR(30) NOT NULL,
    term_number INTEGER NOT NULL CHECK (term_number IN (1, 2, 3)),
    aggregate_score DECIMAL(5, 2) NOT NULL,
    result_document_url VARCHAR(500) NOT NULL,
    date_of_issuance DATE,
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_child_term_result UNIQUE (citizen_code, academic_session, class_grade, term_number)
);

CREATE TABLE IF NOT EXISTS health.child_immunizations (
    id BIGSERIAL PRIMARY KEY,
    citizen_code VARCHAR(30) NOT NULL,
    vaccine_name VARCHAR(100) NOT NULL,
    date_administered DATE NOT NULL,
    facility_name VARCHAR(255) NOT NULL,
    batch_number VARCHAR(100),
    card_photo_url VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS health.child_clinical_encounters (
    id BIGSERIAL PRIMARY KEY,
    citizen_code VARCHAR(30) NOT NULL,
    hospital_name VARCHAR(255) NOT NULL,
    visit_date DATE NOT NULL,
    ailment VARCHAR(255) NOT NULL,
    treatment_notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS citizen_profile.child_vocational_trades (
    id BIGSERIAL PRIMARY KEY,
    citizen_code VARCHAR(30) UNIQUE NOT NULL,
    trade_type VARCHAR(150) NOT NULL,
    training_center_or_master_name VARCHAR(255) NOT NULL,
    center_address VARCHAR(255) NOT NULL,
    registration_date DATE NOT NULL,
    duration_in_months INTEGER NOT NULL CHECK (duration_in_months > 0),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_child_academic_code ON education.child_academic_profiles(citizen_code);
CREATE INDEX IF NOT EXISTS idx_child_term_results_code ON education.child_term_results(citizen_code);
CREATE INDEX IF NOT EXISTS idx_child_immunizations_code ON health.child_immunizations(citizen_code);
CREATE INDEX IF NOT EXISTS idx_child_encounters_code ON health.child_clinical_encounters(citizen_code);
CREATE INDEX IF NOT EXISTS idx_child_vocational_code ON citizen_profile.child_vocational_trades(citizen_code);

