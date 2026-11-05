-- Migration: V32__adult_education_economic_and_employment.sql
-- Description: Creates adult tertiary education tables and adult economic, employment, retirement, and HMO profiles

-- 1. Adult Tertiary Academic Profiles
CREATE TABLE IF NOT EXISTS education.adult_tertiary_profiles (
    id BIGSERIAL PRIMARY KEY,
    citizen_code VARCHAR(50) NOT NULL UNIQUE,
    institution_name VARCHAR(255) NOT NULL,
    institution_type VARCHAR(50) NOT NULL, -- FEDERAL, STATE, PRIVATE, POLYTECHNIC, COLLEGE_OF_EDUCATION, MONOTECHNIC
    course_of_study VARCHAR(255) NOT NULL,
    duration_of_course_years INTEGER NOT NULL CHECK (duration_of_course_years > 0),
    current_level VARCHAR(50) NOT NULL,    -- 100_LEVEL, 200_LEVEL, 300_LEVEL, 400_LEVEL, 500_LEVEL, 600_LEVEL, ND_1, ND_2, HND_1, HND_2, PGD, MASTERS, PHD
    current_semester VARCHAR(30) NOT NULL DEFAULT 'FIRST_SEMESTER', -- FIRST_SEMESTER, SECOND_SEMESTER
    academic_session VARCHAR(50) NOT NULL, -- e.g. "2025/2026"
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_adult_tertiary_profiles_code ON education.adult_tertiary_profiles(citizen_code);

-- 2. Adult Tertiary Semester/Session Statement of Results
CREATE TABLE IF NOT EXISTS education.adult_tertiary_results (
    id BIGSERIAL PRIMARY KEY,
    citizen_code VARCHAR(50) NOT NULL,
    academic_session VARCHAR(50) NOT NULL,
    academic_level VARCHAR(50) NOT NULL,
    semester VARCHAR(30) NOT NULL,
    gpa NUMERIC(4, 2),
    result_document_url VARCHAR(500) NOT NULL,
    date_of_issuance DATE,
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uq_adult_tertiary_result UNIQUE(citizen_code, academic_session, academic_level, semester)
);

CREATE INDEX IF NOT EXISTS idx_adult_tertiary_results_code ON education.adult_tertiary_results(citizen_code);

-- 3. Adult Economic, Employment, Retirement, and HMO Profiles
CREATE TABLE IF NOT EXISTS citizen_profile.adult_economic_profiles (
    id BIGSERIAL PRIMARY KEY,
    citizen_code VARCHAR(50) NOT NULL UNIQUE,

    -- Track A: Vocational Training
    is_undergoing_vocational_training BOOLEAN NOT NULL DEFAULT FALSE,
    vocational_trade_kind VARCHAR(255),
    vocational_center_name VARCHAR(255),
    vocational_center_location VARCHAR(255),
    vocational_duration_months INTEGER,

    -- Track B: Business Ownership & Enterprise
    has_business BOOLEAN NOT NULL DEFAULT FALSE,
    business_name VARCHAR(255),
    business_nature VARCHAR(255),
    is_cac_registered BOOLEAN DEFAULT FALSE,
    cac_registration_number VARCHAR(100),

    -- Track C: Employment
    is_employed BOOLEAN NOT NULL DEFAULT FALSE,
    employer_name VARCHAR(255),
    employer_address VARCHAR(255),
    nature_of_employment VARCHAR(50), -- FULL_TIME, PART_TIME, CONTRACT, GIG_FREELANCE

    -- Track D: Unemployment
    is_unemployed BOOLEAN NOT NULL DEFAULT FALSE,
    unemployed_desired_next_step VARCHAR(50), -- SEARCH_FOR_JOBS, FUNDS_FOR_BUSINESS, CONTINUE_WITH_SCHOOL, VOCATIONAL_SKILL_ACQUISITION, OTHER
    other_intervention_details TEXT,

    -- Track E: Senior Citizens, Retirement & Care Home
    is_retired BOOLEAN NOT NULL DEFAULT FALSE,
    pension_provider_name VARCHAR(255),
    interested_in_adult_care_home BOOLEAN NOT NULL DEFAULT FALSE,

    -- Track F: Medical HMO Coverage
    has_hmo BOOLEAN NOT NULL DEFAULT FALSE,
    hmo_provider_name VARCHAR(255),
    hmo_policy_number VARCHAR(100),

    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_adult_economic_profiles_code ON citizen_profile.adult_economic_profiles(citizen_code);

