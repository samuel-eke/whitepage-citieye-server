-- Migration: V29__officer_employment_schema.sql
-- Creates dedicated PostgreSQL table for Field Officer employment declarations and details.
-- Follows existing FK and citizen_code conventions in auth schema.

CREATE TABLE IF NOT EXISTS auth.officer_employment (
    id BIGSERIAL PRIMARY KEY,
    officer_id BIGINT UNIQUE REFERENCES auth.admin_user(id) ON DELETE CASCADE,
    officer_code VARCHAR(30) UNIQUE NOT NULL REFERENCES auth.admin_user(citizen_code) ON DELETE CASCADE,
    currently_employed BOOLEAN NOT NULL,
    role VARCHAR(150),
    workplace_name VARCHAR(255),
    workplace_address TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_officer_employment_details CHECK (
        (currently_employed = FALSE AND role IS NULL AND workplace_name IS NULL AND workplace_address IS NULL)
        OR
        (currently_employed = TRUE 
         AND role IS NOT NULL AND LENGTH(TRIM(role)) > 0 
         AND workplace_name IS NOT NULL AND LENGTH(TRIM(workplace_name)) > 0 
         AND workplace_address IS NOT NULL AND LENGTH(TRIM(workplace_address)) > 0)
    )
);

-- Fast lookup indexes
CREATE INDEX IF NOT EXISTS idx_officer_employment_code ON auth.officer_employment(officer_code);
CREATE INDEX IF NOT EXISTS idx_officer_employment_officer_id ON auth.officer_employment(officer_id);
CREATE INDEX IF NOT EXISTS idx_officer_employment_status ON auth.officer_employment(currently_employed);
