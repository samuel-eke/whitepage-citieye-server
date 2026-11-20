-- ============================================================================
-- CitiEye PostgreSQL Dummy Data Seeder: 1,000 Citizens Across All Demographics
-- ============================================================================
-- Populates:
--   1. auth.users_auth (1,000 citizens across all 11 age cohorts, states, LGAs)
--   2. citizen_profile.profiles (all cohort-specific progressive fields)
--   3. education.child_academic_profiles & education.child_term_results
--   4. citizen_profile.child_vocational_trades
--   5. health.child_immunizations & health.child_clinical_encounters
--   6. education.adult_tertiary_profiles & education.adult_tertiary_results
--   7. citizen_profile.adult_economic_profiles (employed, business, unemployed,
--      vocational, retired/pension, care home interest, HMO)
--   8. citizen_profile.adult_family_profiles (single, married/polygamous,
--      divorced, widowed, with/without children)
--   9. health.maternal_health_profiles (pregnant/ANC/trimesters/high-risk)
--  10. health.health_records & education.education_records (if an admin/officer exists)
--  11. Refreshes all analytics materialized views
--
-- Default login password for all seeded citizens: Password123!
-- ============================================================================

DO $$
DECLARE
    -- Precompute bcrypt hash once for fast bulk insertion of 1,000 rows
    v_hashed_pw TEXT := auth.crypt('Password123!', auth.gen_salt('bf', 12));
    v_offset BIGINT := COALESCE((SELECT MAX(id) FROM auth.users_auth), 0) + 1000;
    v_officer_code VARCHAR(30) := (SELECT citizen_code FROM auth.admin_user LIMIT 1);

    -- Reference arrays for realistic Nigerian demographics
    v_male_first TEXT[] := ARRAY[
        'Emeka', 'Chukwudi', 'Tunde', 'Adebayo', 'Ibrahim', 'Musa', 'Sani', 'Uche',
        'Osaze', 'Efe', 'Chinedu', 'Kelechi', 'Babatunde', 'Femi', 'Yakubu', 'Abdullahi',
        'Oluwaseun', 'Nnamdi', 'Tariq', 'Idris', 'Rotimi', 'Segun', 'Obinna', 'Ikenna'
    ];
    v_female_first TEXT[] := ARRAY[
        'Chidera', 'Ngozi', 'Amina', 'Zainab', 'Funke', 'Bisi', 'Eseosa', 'Ivie',
        'Adaeze', 'Fatima', 'Hauwa', 'Tolu', 'Yemi', 'Nneka', 'Chioma', 'Aisha',
        'Oluwakemi', 'Ifunanya', 'Mariam', 'Halima', 'Kemi', 'Chinyere', 'Rukayat', 'Ejiro'
    ];
    v_last_names TEXT[] := ARRAY[
        'Okafor', 'Adeyemi', 'Bello', 'Ibrahim', 'Obasanjo', 'Eze', 'Okonkwo', 'Ojo',
        'Mohammed', 'Suleiman', 'Ighodaro', 'Osagie', 'Nwosu', 'Adewale', 'Danjuma', 'Abubakar',
        'Balogun', 'Chukwu', 'Williams', 'Lawal', 'Umar', 'Ogbonna', 'Akinola', 'Garba'
    ];
    v_middle_names TEXT[] := ARRAY[
        'Chukwuemeka', 'Grace', 'Bello', 'Ade', 'John', 'Mary', 'Olu', 'Isa',
        'Ngozi', 'Daniel', 'Blessing', 'Sadiq', 'Victoria', 'Samuel', NULL
    ];

    -- State -> LGA mappings matching auth.nigerian_state enum
    v_states auth.nigerian_state[] := ARRAY[
        'Edo'::auth.nigerian_state, 'Lagos'::auth.nigerian_state, 'Abia'::auth.nigerian_state,
        'FCT'::auth.nigerian_state, 'Kano'::auth.nigerian_state, 'Rivers'::auth.nigerian_state,
        'Oyo'::auth.nigerian_state, 'Enugu'::auth.nigerian_state, 'Kaduna'::auth.nigerian_state,
        'Delta'::auth.nigerian_state, 'Ogun'::auth.nigerian_state, 'Anambra'::auth.nigerian_state
    ];
    v_lgas TEXT[] := ARRAY[
        'Oredo', 'Ikeja', 'Aba North', 'Abuja Municipal', 'Nasarawa', 'Port Harcourt',
        'Ibadan North', 'Enugu North', 'Kaduna North', 'Oshimili South', 'Abeokuta South', 'Awka South'
    ];
    v_alt_lgas TEXT[] := ARRAY[
        'Egor', 'Eti-Osa', 'Umuahia North', 'Gwagwalada', 'Tarauni', 'Obio/Akpor',
        'Ogbomosho North', 'Nsukka', 'Zaria', 'Warri South', 'Sagamu', 'Nnewi North'
    ];

    v_blood_groups TEXT[] := ARRAY['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'];
    v_genotypes TEXT[] := ARRAY['AA', 'AS', 'SS', 'AC'];
    v_schools_primary TEXT[] := ARRAY[
        'Edo Model Primary School', 'Ikeja Primary School', 'Aba Central Primary',
        'Garki Model Primary', 'Kano Municipal Primary', 'Port Harcourt Model Primary'
    ];
    v_schools_sec TEXT[] := ARRAY[
        'Edo College, Benin', 'Kings College, Lagos', 'Federal Government College, Enugu',
        'Government Secondary School, Garki', 'Rumfa College, Kano', 'Archdeacon Crowther Memorial'
    ];
    v_universities TEXT[] := ARRAY[
        'University of Benin', 'University of Lagos', 'University of Nigeria, Nsukka',
        'Ahmadu Bello University', 'University of Ibadan', 'University of Port Harcourt',
        'Yaba College of Technology', 'Federal Polytechnic, Auchi'
    ];
    v_courses TEXT[] := ARRAY[
        'Computer Science', 'Medicine and Surgery', 'Civil Engineering', 'Law',
        'Economics', 'Nursing Science', 'Accounting', 'Agricultural Science'
    ];
    v_trades TEXT[] := ARRAY[
        'Solar Panel Installation', 'Tailoring & Fashion Design', 'Software & Web Development',
        'Auto Mechatronics', 'Catering & Confectionery', 'Electrical Wiring', 'Plumbing'
    ];
    v_hospitals TEXT[] := ARRAY[
        'UBTH Benin City', 'Lagos University Teaching Hospital', 'National Hospital Abuja',
        'Aminu Kano Teaching Hospital', 'UPTH Port Harcourt', 'UCH Ibadan'
    ];
    v_pfas TEXT[] := ARRAY[
        'Stanbic IBTC Pension', 'ARM Pension Managers', 'Access Pensions',
        'Leadway Pensure PFA', 'Premium Pension Limited', 'Trustfund Pensions'
    ];
    v_hmos TEXT[] := ARRAY[
        'Hygeia HMO', 'AXA Mansard Health', 'Reliance HMO',
        'Avon Healthcare', 'Leadway Health', 'Total Health Trust'
    ];
    v_industries TEXT[] := ARRAY[
        'Technology & ICT', 'Healthcare', 'Agriculture', 'Finance & Banking',
        'Manufacturing', 'Education', 'Retail & Commerce', 'Construction'
    ];

    -- Loop & per-citizen variables
    i INT;
    v_idx BIGINT;
    v_age INT;
    v_dob DATE;
    v_gender auth.gender_type;
    v_first TEXT;
    v_middle TEXT;
    v_last TEXT;
    v_state_orig auth.nigerian_state;
    v_state_res auth.nigerian_state;
    v_lga_orig TEXT;
    v_lga_res TEXT;
    v_email TEXT;
    v_phone TEXT;
    v_nin CHAR(11);
    v_parent_nin CHAR(11);
    v_citizen_code VARCHAR(30);
    v_adult_nins TEXT[] := ARRAY[]::TEXT[];
    v_emp_status citizen_profile.employment_status_type;
    v_marital TEXT;
    v_wives INT;
    v_has_children BOOLEAN;
    v_num_children INT;
    v_is_pregnant BOOLEAN;
    v_inserted BOOLEAN;
    v_retry INT;
    v_state_idx INT;
    v_res_idx INT;
BEGIN
    -- ========================================================================
    -- PASS 1: Insert 700 ADULTS first (ages 18 to 82, i = 301..1000)
    --         so their NINs can serve as real parent_nin links for minors.
    -- ========================================================================
    FOR i IN 301..1000 LOOP
        v_idx := v_offset + i;

        -- Spread across Adult cohorts:
        -- 301..460  (160): 19-26 Higher Education & Skill Acquisition
        -- 461..600  (140): 27-32 Workforce Integration
        -- 601..720  (120): 33-41 Career Growth & Family Stability
        -- 721..780  (60):  42-44 Mid-Life Reinvention
        -- 781..840  (60):  45-48 Legacy & Stability Planning
        -- 841..900  (60):  49-54 Pre-Retirement Transition
        -- 901..950  (50):  55-60 Active Aging
        -- 951..1000 (50):  61-82 Elderly Care & Support
        IF i <= 460 THEN
            v_age := 19 + (i % 8);        -- 19..26
        ELSIF i <= 600 THEN
            v_age := 27 + (i % 6);        -- 27..32
        ELSIF i <= 720 THEN
            v_age := 33 + (i % 9);        -- 33..41
        ELSIF i <= 780 THEN
            v_age := 42 + (i % 3);        -- 42..44
        ELSIF i <= 840 THEN
            v_age := 45 + (i % 4);        -- 45..48
        ELSIF i <= 900 THEN
            v_age := 49 + (i % 6);        -- 49..54
        ELSIF i <= 950 THEN
            v_age := 55 + (i % 6);        -- 55..60
        ELSE
            v_age := 61 + (i % 22);       -- 61..82
        END IF;

        v_dob := (CURRENT_DATE - (v_age * INTERVAL '1 year') - ((i % 360) * INTERVAL '1 day'))::date;
        v_gender := CASE WHEN (i % 2 = 0) THEN 'male'::auth.gender_type ELSE 'female'::auth.gender_type END;

        IF v_gender = 'male' THEN
            v_first := v_male_first[1 + (i % array_length(v_male_first, 1))];
        ELSE
            v_first := v_female_first[1 + (i % array_length(v_female_first, 1))];
        END IF;
        v_middle := v_middle_names[1 + (i % array_length(v_middle_names, 1))];
        v_last := v_last_names[1 + ((i * 3) % array_length(v_last_names, 1))];

        v_state_idx := 1 + (i % array_length(v_states, 1));
        v_res_idx := 1 + ((i + (i % 3)) % array_length(v_states, 1));
        v_state_orig := v_states[v_state_idx];
        v_state_res := v_states[v_res_idx];
        v_lga_orig := CASE WHEN (i % 2 = 0) THEN v_lgas[v_state_idx] ELSE v_alt_lgas[v_state_idx] END;
        v_lga_res := CASE WHEN (i % 3 = 0) THEN v_alt_lgas[v_res_idx] ELSE v_lgas[v_res_idx] END;

        -- Unique NIN (11 digits), email (10% NULL for rural/unbanked coverage), phone
        v_nin := LPAD((20000000000::bigint + v_idx)::text, 11, '0');
        v_email := CASE WHEN (i % 10 = 0) THEN NULL ELSE 'citizen.' || v_idx || '@citieye.ng' END;
        v_phone := CASE WHEN (i % 25 = 0) THEN NULL ELSE '080' || LPAD((v_idx % 100000000)::text, 8, '0') END;

        -- Retry loop in case of random 6-digit citizen_code collision
        v_inserted := FALSE;
        v_retry := 0;
        WHILE NOT v_inserted AND v_retry < 5 LOOP
            BEGIN
                INSERT INTO auth.users_auth (
                    first_name, middle_name, last_name, phone_number, email,
                    date_of_birth, password, nin, parent_nin, lga, residence_lga,
                    address, state_of_residence, state_of_origin, gender, role
                ) VALUES (
                    v_first, v_middle, v_last, v_phone, v_email,
                    v_dob, v_hashed_pw, v_nin, NULL, v_lga_orig, v_lga_res,
                    (10 + (i % 190))::text || ' Unity Crescent, ' || v_lga_res,
                    v_state_res, v_state_orig, v_gender, 'citizen'::auth.user_role
                ) RETURNING citizen_code INTO v_citizen_code;
                v_inserted := TRUE;
            EXCEPTION WHEN unique_violation THEN
                v_retry := v_retry + 1;
            END;
        END LOOP;

        -- Collect parent-eligible adult NINs (ages 27-54)
        IF v_age BETWEEN 27 AND 54 THEN
            v_adult_nins := array_append(v_adult_nins, v_nin);
        END IF;

        -- Determine employment status enum for citizen_profile.profiles
        IF v_age >= 61 THEN
            v_emp_status := 'unemployed'::citizen_profile.employment_status_type;
        ELSIF (i % 3 = 0) THEN
            v_emp_status := 'employed'::citizen_profile.employment_status_type;
        ELSIF (i % 3 = 1) THEN
            v_emp_status := 'business_owner'::citizen_profile.employment_status_type;
        ELSE
            v_emp_status := 'unemployed'::citizen_profile.employment_status_type;
        END IF;

        v_is_pregnant := (v_gender = 'female' AND v_age BETWEEN 19 AND 42 AND (i % 5 = 0));

        -- Insert comprehensive citizen_profile.profiles row
        INSERT INTO citizen_profile.profiles (
            citizen_code, lga, hometown,
            current_educational_level, highest_educational_qualification, course_of_study,
            age, university_attended, degree_attained, year_of_graduation,
            is_expectant_parent, household_size, is_pregnant,
            blood_group, blood_genotype,
            current_employment_status, place_of_employment_business,
            name_of_employer_business, nature_of_business_job,
            -- Cohort 19-26
            tertiary_institution_name, tertiary_institution_code, nelfund_student_loan,
            cgpa, expected_graduation_year, nysc_callup_number, nysc_posting_state,
            nysc_ppa_address, vocational_licensing, extracurricular_activities,
            post_sec_pathway,
            -- Cohort 27-32
            employment_status, highest_academic_qualification, tin_number, bvn_number,
            monthly_income_range, nhis_enrolled, industry_sector,
            business_registration_number, nysc_discharge_cert,
            -- Cohort 33-41
            marital_status, dependent_children_count, housing_tenure_status,
            nhf_contributor, cps_pension_pin, farming_land_ownership,
            cooperative_membership, chronic_health_registry,
            -- Cohort 42-44
            reskilling_interest, physical_obsolescence_risk, family_education_burden,
            business_expansion_capital, cardio_screening_date, primary_income_source,
            digital_upskilling_count, interest_in_political_office,
            -- Cohort 45-48
            estate_plan_will_registered, land_title_number, life_insurance_enrolled,
            elder_dependents_count, hypertension_diabetes_flag, secondary_income_sector,
            cooperative_savings_status,
            -- Cohort 49-54
            expected_retirement_age, years_of_service, retirement_livelihood_plan,
            pfa_pension_balance_range, relocation_post_retirement, annual_geriatric_checkup,
            mortgage_outstanding, co_dependent_students,
            -- Cohort 55-60
            active_aging_status, senior_mentor_interest, senior_center_membership,
            mobility_level, primary_geriatric_clinic, nhis_senior_plan, social_support_network,
            -- Cohort 61+
            pension_disbursement_status, primary_caregiver_name, primary_caregiver_phone,
            elderly_living_arrangement, adl_assistance_level, chronic_illness_diagnoses,
            clean_water_electricity, nassp_welfare_registered,
            updated_at
        ) VALUES (
            v_citizen_code, v_lga_orig, v_lga_orig || ' Central',
            CASE WHEN v_age <= 26 THEN 'Tertiary' ELSE 'Completed' END,
            CASE (i % 5) WHEN 0 THEN 'B.Sc' WHEN 1 THEN 'HND' WHEN 2 THEN 'SSCE' WHEN 3 THEN 'M.Sc' ELSE 'OND' END,
            v_courses[1 + (i % array_length(v_courses, 1))],
            v_age,
            v_universities[1 + (i % array_length(v_universities, 1))],
            CASE (i % 4) WHEN 0 THEN 'B.Sc' WHEN 1 THEN 'B.Eng' WHEN 2 THEN 'LL.B' ELSE 'HND' END,
            CASE WHEN v_age > 24 THEN (EXTRACT(YEAR FROM CURRENT_DATE)::int - (v_age - 23)) ELSE NULL END,
            v_is_pregnant OR (v_gender = 'male' AND v_age BETWEEN 25 AND 40 AND i % 8 = 0),
            1 + (i % 7),
            v_is_pregnant,
            v_blood_groups[1 + (i % array_length(v_blood_groups, 1))],
            v_genotypes[1 + (i % array_length(v_genotypes, 1))],
            v_emp_status,
            v_lga_res || ' Commercial District',
            CASE WHEN v_emp_status = 'employed' THEN 'Apex Solutions Ltd'
                 WHEN v_emp_status = 'business_owner' THEN v_last || ' Enterprises'
                 ELSE NULL END,
            v_industries[1 + (i % array_length(v_industries, 1))],
            -- Cohort 19-26
            CASE WHEN v_age BETWEEN 19 AND 26 THEN v_universities[1 + (i % array_length(v_universities, 1))] ELSE NULL END,
            CASE WHEN v_age BETWEEN 19 AND 26 THEN 'UNI-' || LPAD((i % 50)::text, 3, '0') ELSE NULL END,
            (v_age BETWEEN 19 AND 26 AND i % 3 = 0),
            CASE WHEN v_age BETWEEN 19 AND 26 THEN ROUND((2.50 + ((i % 25) * 0.1))::numeric, 2) ELSE NULL END,
            CASE WHEN v_age BETWEEN 19 AND 26 THEN EXTRACT(YEAR FROM CURRENT_DATE)::int + (i % 4) ELSE NULL END,
            CASE WHEN v_age BETWEEN 22 AND 26 THEN 'NYSC/2026/' || LPAD(i::text, 5, '0') ELSE NULL END,
            CASE WHEN v_age BETWEEN 22 AND 26 THEN (v_states[1 + ((i + 2) % array_length(v_states, 1))])::text ELSE NULL END,
            CASE WHEN v_age BETWEEN 22 AND 26 THEN 'State Ministry of Works, ' || v_lga_res ELSE NULL END,
            CASE WHEN v_age BETWEEN 19 AND 30 AND i % 4 = 0 THEN 'NABTEB Certified' ELSE NULL END,
            CASE WHEN v_age BETWEEN 19 AND 26 THEN 'Debate Club, Tech Hub' ELSE NULL END,
            CASE WHEN v_age BETWEEN 19 AND 26 THEN (ARRAY['UNIVERSITY', 'POLYTECHNIC', 'VOCATIONAL', 'ENTREPRENEURSHIP'])[1 + (i % 4)] ELSE NULL END,
            -- Cohort 27-32
            v_emp_status::text,
            CASE (i % 4) WHEN 0 THEN 'B.Sc' WHEN 1 THEN 'M.Sc' WHEN 2 THEN 'HND' ELSE 'Ph.D' END,
            'TIN' || LPAD((v_idx % 10000000)::text, 7, '0'),
            LPAD((30000000000::bigint + v_idx)::text, 11, '0'),
            (ARRAY['Below 50k', '50k - 150k', '150k - 350k', '350k - 750k', 'Above 750k'])[1 + (i % 5)],
            (i % 2 = 0),
            v_industries[1 + (i % array_length(v_industries, 1))],
            CASE WHEN v_emp_status = 'business_owner' THEN 'BN-' || LPAD(v_idx::text, 7, '0') ELSE NULL END,
            CASE WHEN v_age >= 25 THEN 'NYSC-DC-' || LPAD(i::text, 6, '0') ELSE NULL END,
            -- Cohort 33-41
            (ARRAY['Single', 'Married', 'Divorced', 'Widowed'])[1 + (i % 4)],
            CASE WHEN v_age >= 28 THEN (i % 5) ELSE 0 END,
            (ARRAY['Rented', 'Owner-Occupied', 'Family House', 'Mortgaged'])[1 + (i % 4)],
            (v_age >= 25 AND i % 3 = 0),
            CASE WHEN v_age >= 25 THEN 'PEN' || LPAD(v_idx::text, 12, '0') ELSE NULL END,
            (i % 4 = 0),
            CASE WHEN i % 3 = 0 THEN 'Farmers & Traders Cooperative' ELSE NULL END,
            CASE WHEN v_age >= 35 AND i % 6 = 0 THEN 'Mild Hypertension' ELSE 'None' END,
            -- Cohort 42-44
            (v_age BETWEEN 40 AND 50 AND i % 2 = 0),
            CASE WHEN v_age BETWEEN 42 AND 50 THEN (ARRAY['Low', 'Medium', 'High'])[1 + (i % 3)] ELSE NULL END,
            CASE WHEN v_age >= 38 THEN (i % 4) ELSE 0 END,
            (v_emp_status = 'business_owner' AND i % 2 = 0),
            CASE WHEN v_age >= 40 THEN (CURRENT_DATE - ((i % 300) * INTERVAL '1 day'))::date ELSE NULL END,
            CASE WHEN v_emp_status = 'employed' THEN 'Salary' WHEN v_emp_status = 'business_owner' THEN 'Trade/Business' ELSE 'Family Support' END,
            (i % 5),
            (i % 20 = 0),
            -- Cohort 45-48
            (v_age >= 45 AND i % 3 = 0),
            CASE WHEN v_age >= 45 AND i % 3 = 0 THEN 'COFO-' || v_idx ELSE NULL END,
            (v_age >= 35 AND i % 2 = 0),
            CASE WHEN v_age >= 40 THEN (i % 3) ELSE 0 END,
            (v_age >= 45 AND i % 4 = 0),
            CASE WHEN i % 2 = 0 THEN 'Real Estate' ELSE 'Agribusiness' END,
            (i % 2 = 0),
            -- Cohort 49-54
            CASE WHEN v_age >= 49 THEN 60 + (i % 6) ELSE NULL END,
            CASE WHEN v_age >= 49 THEN 15 + (i % 20) ELSE NULL END,
            CASE WHEN v_age >= 49 THEN (ARRAY['Pension Drawdown', 'Farming', 'Consultancy', 'Rental Income'])[1 + (i % 4)] ELSE NULL END,
            CASE WHEN v_age >= 49 THEN (ARRAY['1M - 5M', '5M - 15M', '15M - 30M', 'Above 30M'])[1 + (i % 4)] ELSE NULL END,
            CASE WHEN v_age >= 49 THEN v_lga_orig ELSE NULL END,
            CASE WHEN v_age >= 50 THEN (CURRENT_DATE - ((i % 180) * INTERVAL '1 day'))::date ELSE NULL END,
            (v_age BETWEEN 35 AND 55 AND i % 4 = 0),
            CASE WHEN v_age >= 40 THEN (i % 3) ELSE 0 END,
            -- Cohort 55-60
            CASE WHEN v_age >= 55 THEN (ARRAY['Active', 'Semi-Retired', 'Community Leader'])[1 + (i % 3)] ELSE NULL END,
            (v_age >= 55 AND i % 2 = 0),
            (v_age >= 55 AND i % 3 = 0),
            CASE WHEN v_age >= 55 THEN (ARRAY['Independent', 'Assisted Walking', 'Wheelchair'])[1 + (i % 3)] ELSE NULL END,
            CASE WHEN v_age >= 55 THEN v_hospitals[1 + (i % array_length(v_hospitals, 1))] ELSE NULL END,
            (v_age >= 55 AND i % 2 = 0),
            CASE WHEN v_age >= 55 THEN (ARRAY['Strong Family', 'Community Group', 'Isolated'])[1 + (i % 3)] ELSE NULL END,
            -- Cohort 61+
            CASE WHEN v_age >= 61 THEN (ARRAY['Active', 'Pending', 'Delayed', 'None'])[1 + (i % 4)] ELSE NULL END,
            CASE WHEN v_age >= 61 THEN v_female_first[1 + (i % 10)] || ' ' || v_last ELSE NULL END,
            CASE WHEN v_age >= 61 THEN '081' || LPAD((v_idx % 100000000)::text, 8, '0') ELSE NULL END,
            CASE WHEN v_age >= 61 THEN (ARRAY['With Family', 'Alone', 'Care Home'])[1 + (i % 3)] ELSE NULL END,
            CASE WHEN v_age >= 61 THEN (ARRAY['None', 'Partial', 'Full'])[1 + (i % 3)] ELSE NULL END,
            CASE WHEN v_age >= 61 THEN (ARRAY['Arthritis', 'Diabetes Type 2', 'Hypertension', 'None'])[1 + (i % 4)] ELSE NULL END,
            (i % 5 != 0),
            (v_age >= 61 AND i % 3 = 0),
            CURRENT_TIMESTAMP
        );

        -- Adult Tertiary Education (for ages 19-26, ~70% enrolled)
        IF v_age BETWEEN 19 AND 26 AND (i % 10 != 0) THEN
            INSERT INTO education.adult_tertiary_profiles (
                citizen_code, institution_name, institution_type, course_of_study,
                duration_of_course_years, current_level, current_semester, academic_session
            ) VALUES (
                v_citizen_code,
                v_universities[1 + (i % array_length(v_universities, 1))],
                (ARRAY['FEDERAL', 'STATE', 'PRIVATE', 'POLYTECHNIC', 'COLLEGE_OF_EDUCATION', 'MONOTECHNIC'])[1 + (i % 6)],
                v_courses[1 + (i % array_length(v_courses, 1))],
                4 + (i % 2),
                (ARRAY['100_LEVEL', '200_LEVEL', '300_LEVEL', '400_LEVEL', 'ND_1', 'HND_2', 'MASTERS'])[1 + (i % 7)],
                CASE WHEN i % 2 = 0 THEN 'FIRST_SEMESTER' ELSE 'SECOND_SEMESTER' END,
                '2025/2026'
            );

            INSERT INTO education.adult_tertiary_results (
                citizen_code, academic_session, academic_level, semester, gpa,
                result_document_url, date_of_issuance, notes
            ) VALUES (
                v_citizen_code,
                '2024/2025',
                (ARRAY['100_LEVEL', '200_LEVEL', '300_LEVEL'])[1 + (i % 3)],
                'SECOND_SEMESTER',
                ROUND((2.40 + ((i % 26) * 0.10))::numeric, 2),
                'https://storage.citieye.ng/results/tertiary/' || v_citizen_code || '.pdf',
                CURRENT_DATE - INTERVAL '90 days',
                'Verified academic transcript'
            );
        END IF;

        -- Adult Economic, Employment, Retirement & HMO Profile (all 700 adults)
        INSERT INTO citizen_profile.adult_economic_profiles (
            citizen_code,
            is_undergoing_vocational_training, vocational_trade_kind, vocational_center_name, vocational_center_location, vocational_duration_months,
            has_business, business_name, business_nature, is_cac_registered, cac_registration_number,
            is_employed, employer_name, employer_address, nature_of_employment,
            unemployed_desired_next_step, other_intervention_details,
            is_retired, pension_provider_name, interested_in_adult_care_home,
            has_hmo, hmo_provider_name, hmo_policy_number
        ) VALUES (
            v_citizen_code,
            (v_age <= 35 AND i % 6 = 0),
            CASE WHEN (v_age <= 35 AND i % 6 = 0) THEN v_trades[1 + (i % array_length(v_trades, 1))] ELSE NULL END,
            CASE WHEN (v_age <= 35 AND i % 6 = 0) THEN v_lga_res || ' Skills Hub' ELSE NULL END,
            CASE WHEN (v_age <= 35 AND i % 6 = 0) THEN v_lga_res || ', ' || v_state_res::text ELSE NULL END,
            CASE WHEN (v_age <= 35 AND i % 6 = 0) THEN 6 + (i % 7) ELSE NULL END,

            (v_emp_status = 'business_owner'),
            CASE WHEN v_emp_status = 'business_owner' THEN v_last || ' Ventures' ELSE NULL END,
            CASE WHEN v_emp_status = 'business_owner' THEN v_industries[1 + (i % array_length(v_industries, 1))] ELSE NULL END,
            (v_emp_status = 'business_owner' AND i % 2 = 0),
            CASE WHEN v_emp_status = 'business_owner' AND i % 2 = 0 THEN 'RC-' || (100000 + v_idx) ELSE NULL END,

            (v_emp_status = 'employed'),
            CASE WHEN v_emp_status = 'employed' THEN 'Nigerian ' || v_industries[1 + (i % array_length(v_industries, 1))] || ' Corp' ELSE NULL END,
            CASE WHEN v_emp_status = 'employed' THEN 'Plot ' || (i % 90 + 1) || ', ' || v_lga_res ELSE NULL END,
            CASE WHEN v_emp_status = 'employed' THEN (ARRAY['FULL_TIME', 'PART_TIME', 'CONTRACT', 'GIG_FREELANCE'])[1 + (i % 4)] ELSE NULL END,

            CASE WHEN v_emp_status = 'unemployed' AND v_age < 61 THEN
                (ARRAY['SEARCH_FOR_JOBS', 'FUNDS_FOR_BUSINESS', 'CONTINUE_WITH_SCHOOL', 'VOCATIONAL_SKILL_ACQUISITION', 'OTHER'])[1 + (i % 5)]
            ELSE NULL END,
            CASE WHEN v_emp_status = 'unemployed' AND v_age < 61 AND (i % 5 = 4) THEN 'Needs agricultural equipment grant' ELSE NULL END,

            (v_age >= 60),
            CASE WHEN v_age >= 50 THEN v_pfas[1 + (i % array_length(v_pfas, 1))] ELSE NULL END,
            (v_age >= 61 AND i % 4 = 0),

            (i % 2 = 0),
            CASE WHEN i % 2 = 0 THEN v_hmos[1 + (i % array_length(v_hmos, 1))] ELSE NULL END,
            CASE WHEN i % 2 = 0 THEN 'HMO-' || v_idx ELSE NULL END
        );

        -- Adult Family & Marital Demographics (all 700 adults)
        v_marital := (ARRAY['SINGLE', 'MARRIED', 'DIVORCED', 'WIDOWED'])[
            CASE
                WHEN v_age < 24 THEN 1 + (i % 2) -- mostly single/married
                WHEN v_age >= 65 AND i % 3 = 0 THEN 4 -- widowed
                ELSE 1 + (i % 4)
            END
        ];
        v_wives := CASE WHEN v_gender = 'male' AND v_marital = 'MARRIED' THEN 1 + (CASE WHEN i % 7 = 0 THEN 1 + (i % 3) ELSE 0 END) ELSE NULL END;
        v_has_children := (v_marital != 'SINGLE' OR i % 5 = 0) AND v_age >= 22;
        v_num_children := CASE WHEN v_has_children THEN 1 + (i % 5) ELSE 0 END;

        INSERT INTO citizen_profile.adult_family_profiles (
            citizen_code, gender, marital_status, number_of_wives, has_children, number_of_children
        ) VALUES (
            v_citizen_code, UPPER(v_gender::text), v_marital, v_wives, v_has_children, v_num_children
        );

        -- Maternal Health Profile (Adult Females ages 19-45)
        IF v_gender = 'female' AND v_age BETWEEN 19 AND 45 THEN
            INSERT INTO health.maternal_health_profiles (
                citizen_code, is_pregnant, has_started_antenatal, antenatal_hospital_name,
                estimated_due_date, trimester, high_risk_pregnancy_flag, anc_visits_count, notes
            ) VALUES (
                v_citizen_code,
                v_is_pregnant,
                CASE WHEN v_is_pregnant THEN (i % 4 != 0) ELSE FALSE END,
                CASE WHEN v_is_pregnant AND (i % 4 != 0) THEN v_hospitals[1 + (i % array_length(v_hospitals, 1))] ELSE NULL END,
                CASE WHEN v_is_pregnant THEN (CURRENT_DATE + ((30 + (i % 200)) * INTERVAL '1 day'))::date ELSE NULL END,
                CASE WHEN v_is_pregnant THEN 1 + (i % 3) ELSE NULL END,
                (v_is_pregnant AND i % 6 = 0),
                CASE WHEN v_is_pregnant AND (i % 4 != 0) THEN 1 + (i % 6) ELSE 0 END,
                CASE WHEN v_is_pregnant THEN 'Routine maternal tracking active' ELSE 'Not currently pregnant' END
            );
        END IF;

        -- Officer Health & Education Audit Records (sample across adults if officer exists)
        IF v_officer_code IS NOT NULL AND (i % 5 = 0) THEN
            INSERT INTO health.health_records (
                citizen_code, officer_code, record_type, description,
                common_blood_group, common_blood_genotype, common_is_expectant_parent,
                common_is_pregnant, common_history_of_diabetes, common_hereditary_disease,
                common_nhis_enrolled, common_nhis_senior_plan_active
            ) VALUES (
                v_citizen_code, v_officer_code, 'SCREENING', 'Periodic adult wellness screening',
                v_blood_groups[1 + (i % array_length(v_blood_groups, 1))],
                v_genotypes[1 + (i % array_length(v_genotypes, 1))],
                v_is_pregnant, v_is_pregnant, (v_age >= 45 AND i % 4 = 0),
                CASE WHEN i % 10 = 0 THEN 'Sickle Cell Trait' ELSE 'None' END,
                (i % 2 = 0), (v_age >= 55 AND i % 2 = 0)
            );
        END IF;
    END LOOP;

    -- ========================================================================
    -- PASS 2: Insert 300 MINORS & TRANSITIONING YOUTH (ages 0 to 18, i = 1..300)
    --         Linked via parent_nin to the adults created in Pass 1!
    -- ========================================================================
    FOR i IN 1..300 LOOP
        v_idx := v_offset + i;

        -- 1..80   (80):  0-5  Early Childhood Development
        -- 81..180 (100): 6-11 Foundational Education
        -- 181..300 (120): 12-18 Secondary Education & Career Awareness (includes 16-17 grace & 18yr adults)
        IF i <= 80 THEN
            v_age := i % 6;               -- 0..5
        ELSIF i <= 180 THEN
            v_age := 6 + (i % 6);         -- 6..11
        ELSE
            v_age := 12 + (i % 7);        -- 12..18
        END IF;

        v_dob := (CURRENT_DATE - (v_age * INTERVAL '1 year') - ((i % 350) * INTERVAL '1 day'))::date;
        v_gender := CASE WHEN (i % 2 = 0) THEN 'male'::auth.gender_type ELSE 'female'::auth.gender_type END;

        IF v_gender = 'male' THEN
            v_first := v_male_first[1 + (i % array_length(v_male_first, 1))];
        ELSE
            v_first := v_female_first[1 + (i % array_length(v_female_first, 1))];
        END IF;
        v_middle := v_middle_names[1 + (i % array_length(v_middle_names, 1))];
        v_last := v_last_names[1 + ((i * 3) % array_length(v_last_names, 1))];

        v_state_idx := 1 + (i % array_length(v_states, 1));
        v_res_idx := 1 + ((i + (i % 2)) % array_length(v_states, 1));
        v_state_orig := v_states[v_state_idx];
        v_state_res := v_states[v_res_idx];
        v_lga_orig := CASE WHEN (i % 2 = 0) THEN v_lgas[v_state_idx] ELSE v_alt_lgas[v_state_idx] END;
        v_lga_res := CASE WHEN (i % 3 = 0) THEN v_alt_lgas[v_res_idx] ELSE v_lgas[v_res_idx] END;

        -- Pick a real parent NIN from the adult pool
        v_parent_nin := v_adult_nins[1 + (i % array_length(v_adult_nins, 1))];

        -- NIN rules:
        -- Age >= 18: personal NIN required
        -- Age 16-17: half have personal NIN, half rely on parent_nin (grace period)
        -- Age < 16: parent_nin required, personal NIN null
        IF v_age >= 18 THEN
            v_nin := LPAD((20000000000::bigint + v_idx)::text, 11, '0');
        ELSIF v_age BETWEEN 16 AND 17 AND (i % 2 = 0) THEN
            v_nin := LPAD((20000000000::bigint + v_idx)::text, 11, '0');
        ELSE
            v_nin := NULL;
        END IF;

        v_email := CASE WHEN v_age >= 14 AND (i % 3 = 0) THEN 'youth.' || v_idx || '@citieye.ng' ELSE NULL END;
        v_phone := CASE WHEN v_age >= 15 AND (i % 2 = 0) THEN '081' || LPAD((v_idx % 100000000)::text, 8, '0') ELSE NULL END;

        v_inserted := FALSE;
        v_retry := 0;
        WHILE NOT v_inserted AND v_retry < 5 LOOP
            BEGIN
                INSERT INTO auth.users_auth (
                    first_name, middle_name, last_name, phone_number, email,
                    date_of_birth, password, nin, parent_nin, lga, residence_lga,
                    address, state_of_residence, state_of_origin, gender, role
                ) VALUES (
                    v_first, v_middle, v_last, v_phone, v_email,
                    v_dob, v_hashed_pw, v_nin, v_parent_nin, v_lga_orig, v_lga_res,
                    (5 + (i % 80))::text || ' Palm Grove Avenue, ' || v_lga_res,
                    v_state_res, v_state_orig, v_gender, 'citizen'::auth.user_role
                ) RETURNING citizen_code INTO v_citizen_code;
                v_inserted := TRUE;
            EXCEPTION WHEN unique_violation THEN
                v_retry := v_retry + 1;
            END;
        END LOOP;

        -- Insert progressive profile for minors/youth
        INSERT INTO citizen_profile.profiles (
            citizen_code, lga, hometown, current_educational_level, age,
            blood_group, blood_genotype,
            -- Cohort 0-5
            birth_weight_kg, delivery_assistant_type, exclusive_breastfeeding_months,
            vaccination_record_completed, missing_vaccines, is_registered_birth,
            parent_guardian_nin, preschool_enrollment,
            -- Cohort 6-11
            school_name, current_class_grade, finished_primary_6,
            has_first_school_leaving_cert, fslc_grade, school_meals_recipient,
            literacy_score_percent, numeracy_score_percent, average_attendance_rate,
            vision_hearing_pass, commute_distance_km,
            -- Cohort 12-18
            sec_enrollment_status, annual_grade_average, registered_waec, waec_grades,
            registered_neco, neco_grades, exam_subsidy_qualified, preferred_career_track,
            digital_literacy_cert, menstrual_kit_requested, school_fee_indigent_status,
            safeguarding_issue_reported,
            updated_at
        ) VALUES (
            v_citizen_code, v_lga_orig, v_lga_orig,
            CASE WHEN v_age <= 5 THEN 'NURSERY' WHEN v_age <= 11 THEN 'Primary' ELSE 'Secondary' END,
            v_age,
            v_blood_groups[1 + (i % array_length(v_blood_groups, 1))],
            v_genotypes[1 + (i % array_length(v_genotypes, 1))],
            -- Cohort 0-5
            CASE WHEN v_age <= 5 THEN ROUND((2.60 + ((i % 15) * 0.12))::numeric, 2) ELSE NULL END,
            CASE WHEN v_age <= 5 THEN (ARRAY['Doctor/Midwife', 'Nurse', 'Traditional Birth Attendant'])[1 + (i % 3)] ELSE NULL END,
            CASE WHEN v_age <= 5 THEN (i % 7) ELSE NULL END,
            CASE WHEN v_age <= 5 THEN (i % 4 != 0) ELSE NULL END,
            CASE WHEN v_age <= 5 AND (i % 4 = 0) THEN 'Yellow Fever, Measles-2' ELSE NULL END,
            CASE WHEN v_age <= 5 THEN (i % 5 != 0) ELSE NULL END,
            v_parent_nin,
            CASE WHEN v_age BETWEEN 3 AND 5 THEN (i % 2 = 0) ELSE NULL END,
            -- Cohort 6-11
            CASE WHEN v_age BETWEEN 6 AND 11 THEN v_schools_primary[1 + (i % array_length(v_schools_primary, 1))] ELSE NULL END,
            CASE WHEN v_age BETWEEN 6 AND 11 THEN 'PRIMARY_' || (1 + (v_age - 6)) ELSE NULL END,
            CASE WHEN v_age >= 11 THEN TRUE ELSE FALSE END,
            CASE WHEN v_age >= 11 THEN (i % 3 != 0) ELSE FALSE END,
            CASE WHEN v_age >= 11 AND (i % 3 != 0) THEN (ARRAY['Distinction', 'Credit', 'Pass'])[1 + (i % 3)] ELSE NULL END,
            CASE WHEN v_age BETWEEN 6 AND 11 THEN (i % 2 = 0) ELSE NULL END,
            CASE WHEN v_age BETWEEN 6 AND 11 THEN 55 + (i % 45) ELSE NULL END,
            CASE WHEN v_age BETWEEN 6 AND 11 THEN 50 + (i % 50) ELSE NULL END,
            CASE WHEN v_age BETWEEN 6 AND 11 THEN 75 + (i % 25) ELSE NULL END,
            CASE WHEN v_age BETWEEN 6 AND 11 THEN (i % 10 != 0) ELSE NULL END,
            CASE WHEN v_age BETWEEN 6 AND 11 THEN ROUND((0.5 + (i % 6) * 0.8)::numeric, 1) ELSE NULL END,
            -- Cohort 12-18
            CASE WHEN v_age BETWEEN 12 AND 18 THEN (ARRAY['Enrolled', 'Enrolled', 'Dropped Out', 'Graduated'])[1 + (i % 4)] ELSE NULL END,
            CASE WHEN v_age BETWEEN 12 AND 18 THEN ROUND((55.0 + (i % 40))::numeric, 2) ELSE NULL END,
            CASE WHEN v_age BETWEEN 16 AND 18 THEN (i % 2 = 0) ELSE FALSE END,
            CASE WHEN v_age BETWEEN 17 AND 18 AND (i % 2 = 0) THEN 'Math: B2, Eng: B3, Bio: A1' ELSE NULL END,
            CASE WHEN v_age BETWEEN 16 AND 18 THEN (i % 3 = 0) ELSE FALSE END,
            CASE WHEN v_age BETWEEN 17 AND 18 AND (i % 3 = 0) THEN 'Math: C4, Eng: B3, Chem: B2' ELSE NULL END,
            (v_age BETWEEN 15 AND 18 AND i % 4 = 0),
            CASE WHEN v_age BETWEEN 12 AND 18 THEN (ARRAY['STEM', 'Arts & Law', 'Commercial', 'Vocational Tech'])[1 + (i % 4)] ELSE NULL END,
            (v_age BETWEEN 12 AND 18 AND i % 3 = 0),
            (v_gender = 'female' AND v_age BETWEEN 12 AND 18 AND i % 2 = 0),
            (v_age BETWEEN 12 AND 18 AND i % 5 = 0),
            CASE WHEN v_age BETWEEN 12 AND 18 AND i % 25 = 0 THEN 'Bullying intervention requested' ELSE NULL END,
            CURRENT_TIMESTAMP
        );

        -- Child Academic Profile & Term Results (ages 6-17)
        IF v_age BETWEEN 6 AND 17 THEN
            INSERT INTO education.child_academic_profiles (
                citizen_code, school_name, enrollment_date, current_class,
                current_term, academic_session, school_state, school_lga
            ) VALUES (
                v_citizen_code,
                CASE WHEN v_age <= 11 THEN v_schools_primary[1 + (i % array_length(v_schools_primary, 1))]
                     ELSE v_schools_sec[1 + (i % array_length(v_schools_sec, 1))] END,
                (CURRENT_DATE - ((v_age - 5) * INTERVAL '1 year'))::date,
                CASE WHEN v_age <= 11 THEN 'PRIMARY_' || (1 + (v_age - 6))
                     WHEN v_age <= 14 THEN 'JSS_' || (1 + (v_age - 12))
                     ELSE 'SSS_' || (1 + (v_age - 15)) END,
                1 + (i % 3),
                '2025/2026',
                v_state_res::text,
                v_lga_res
            );

            INSERT INTO education.child_term_results (
                citizen_code, academic_session, class_grade, term_number,
                aggregate_score, result_document_url, date_of_issuance, notes
            ) VALUES (
                v_citizen_code,
                '2025/2026',
                CASE WHEN v_age <= 11 THEN 'PRIMARY_' || (1 + (v_age - 6))
                     WHEN v_age <= 14 THEN 'JSS_' || (1 + (v_age - 12))
                     ELSE 'SSS_' || (1 + (v_age - 15)) END,
                1,
                ROUND((58.0 + (i % 38))::numeric, 2),
                'https://storage.citieye.ng/results/child/' || v_citizen_code || '-t1.pdf',
                CURRENT_DATE - INTERVAL '30 days',
                'Promoted / Good standing'
            );
        END IF;

        -- Child Vocational Trades (for teens 14-17 learning a trade)
        IF v_age BETWEEN 14 AND 17 AND (i % 4 = 0) THEN
            INSERT INTO citizen_profile.child_vocational_trades (
                citizen_code, trade_type, training_center_or_master_name,
                center_address, registration_date, duration_in_months
            ) VALUES (
                v_citizen_code,
                v_trades[1 + (i % array_length(v_trades, 1))],
                'Master ' || v_last || ' Technical Workshop',
                'Plot ' || (10 + i % 40) || ', ' || v_lga_res,
                CURRENT_DATE - INTERVAL '60 days',
                12
            );
        END IF;

        -- Pediatric Immunizations (ages 0-11)
        IF v_age <= 11 THEN
            INSERT INTO health.child_immunizations (
                citizen_code, vaccine_name, date_administered, facility_name, batch_number
            ) VALUES (
                v_citizen_code,
                (ARRAY['BCG', 'OPV-3', 'Pentavalent-3', 'Measles-1', 'Yellow Fever'])[1 + (i % 5)],
                (CURRENT_DATE - ((10 + i % 300) * INTERVAL '1 day'))::date,
                v_hospitals[1 + (i % array_length(v_hospitals, 1))],
                'BATCH-NG-' || (1000 + i)
            );
        END IF;

        -- Pediatric Clinical Encounters (sample across minors)
        IF i % 3 = 0 THEN
            INSERT INTO health.child_clinical_encounters (
                citizen_code, hospital_name, visit_date, ailment, treatment_notes
            ) VALUES (
                v_citizen_code,
                v_hospitals[1 + (i % array_length(v_hospitals, 1))],
                (CURRENT_DATE - ((5 + i % 120) * INTERVAL '1 day'))::date,
                (ARRAY['Routine Checkup', 'Malaria Treatment', 'Upper Respiratory Infection', 'Dental Screening'])[1 + (i % 4)],
                'Treated and discharged in stable condition'
            );
        END IF;

        -- Officer Health & Education Audit Records (sample across minors if officer exists)
        IF v_officer_code IS NOT NULL AND (i % 5 = 0) THEN
            INSERT INTO education.education_records (
                citizen_code, officer_code, record_type, institution_name, academic_year,
                class_grade, subject_grades, attendance_rate
            ) VALUES (
                v_citizen_code, v_officer_code, 'ENROLLMENT',
                CASE WHEN v_age <= 11 THEN v_schools_primary[1 + (i % array_length(v_schools_primary, 1))]
                     ELSE v_schools_sec[1 + (i % array_length(v_schools_sec, 1))] END,
                '2025/2026',
                CASE WHEN v_age <= 11 THEN 'PRIMARY_4' ELSE 'SSS_2' END,
                '{"Mathematics": "B2", "English": "A1"}'::jsonb,
                ROUND((82.0 + (i % 18))::numeric, 2)
            );
        END IF;
    END LOOP;

    RAISE NOTICE 'Successfully seeded 1,000 citizens (700 adults + 300 minors/youth).';
END $$;

-- ============================================================================
-- Refresh all analytics materialized views so dashboards reflect the new data
-- ============================================================================
REFRESH MATERIALIZED VIEW analytics.citizen_summary;
REFRESH MATERIALIZED VIEW analytics.citizen_stats_by_state_lga;
REFRESH MATERIALIZED VIEW analytics.cohort_population;
REFRESH MATERIALIZED VIEW analytics.employment_snapshot;
REFRESH MATERIALIZED VIEW analytics.health_snapshot;

