-- Migration: V28__create_hospitals_schema.sql
-- Description: Creates table health.hospitals for field officers to register healthcare facilities
--              and links health.health_records to health.hospitals.

CREATE TABLE IF NOT EXISTS health.hospitals (
    id BIGSERIAL PRIMARY KEY,
    hospital_name VARCHAR(255) NOT NULL,
    hospital_type VARCHAR(100) NOT NULL, -- PRIMARY_HEALTH_CENTER, GENERAL_HOSPITAL, SPECIALIST_HOSPITAL, TEACHING_HOSPITAL, CLINIC, COTTAGE_HOSPITAL
    category VARCHAR(50) NOT NULL DEFAULT 'PUBLIC', -- PUBLIC, PRIVATE, FAITH_BASED, MILITARY, NGO
    state VARCHAR(50) NOT NULL,
    lga VARCHAR(100) NOT NULL,
    ward VARCHAR(100),
    address TEXT NOT NULL,
    contact_phone VARCHAR(50),
    contact_email VARCHAR(100),
    registration_number VARCHAR(100),
    bed_capacity INTEGER DEFAULT 0 CHECK (bed_capacity >= 0),
    has_emergency_services BOOLEAN DEFAULT FALSE,
    has_maternity_services BOOLEAN DEFAULT FALSE,
    has_ambulance_services BOOLEAN DEFAULT FALSE,
    registered_by_officer_code VARCHAR(50) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Indexes for hospital queries and geographic isolation lookups
CREATE INDEX IF NOT EXISTS idx_hospitals_state ON health.hospitals(state);
CREATE INDEX IF NOT EXISTS idx_hospitals_state_lga ON health.hospitals(state, lga);
CREATE INDEX IF NOT EXISTS idx_hospitals_officer ON health.hospitals(registered_by_officer_code);
CREATE INDEX IF NOT EXISTS idx_hospitals_type ON health.hospitals(hospital_type);

-- Link hospital to health_records
ALTER TABLE health.health_records
    ADD COLUMN IF NOT EXISTS hospital_id BIGINT REFERENCES health.hospitals(id) ON DELETE SET NULL,
    ADD COLUMN IF NOT EXISTS hospital_name VARCHAR(255);

CREATE INDEX IF NOT EXISTS idx_health_records_hospital_id ON health.health_records(hospital_id);
