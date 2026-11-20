-- ============================================================================
-- CitiEye PostgreSQL Dummy Data Seeder: 2,000 Citizens Across All Demographics
-- ============================================================================
-- Fully conformant with database schema up to migration V34:
--   • Dropped is_unemployed from citizen_profile.adult_economic_profiles (V34)
--   • Removed fullName from application query contracts
--   • Standardized educational level: NURSERY (replaces legacy PRE_PRIMARY)
--
-- Demographic Breakdown of 2,000 Citizens:
--   • 1,500 Adults (Ages 18 to 85, i = 501..2000):
--       - Undergraduates (~210): Active tertiary enrollment (100L-500L, ND, HND), NELFUND loan data, verified semester results
--       - Postgraduates (~175): Active advanced studies (PGD, MASTERS, PHD) with verified research & coursework results
--       - Not In School (~1,115): Terminal education (FSLC, SSCE_WAEC, OND, BSC), no active tertiary enrollment
--       - Vocational Trainees (~220): Adults undergoing skill acquisition in solar PV, mechatronics, tech, fashion, fabrication
--       - Formally Employed (~400): Corporate & public sector (FULL_TIME, PART_TIME, CONTRACT, GIG_FREELANCE)
--       - Business Owners (~300): Enterprise founders (CAC registered with BN/RC numbers & unregistered informal businesses)
--       - Unemployed (~150): Categorized by intervention path (SEARCH_FOR_JOBS, FUNDS_FOR_BUSINESS, etc.)
--       - Maternal Health (~150): Pregnant adult females across trimesters 1-3, ANC visits, emergency high-risk flags
--       - Family Demographics: SINGLE, MARRIED (including polygamous variations), DIVORCED, WIDOWED
--       - Seniors & Pensioners (250): Ages 60-85, retired status, PFA accounts, CPS pension PIN, care home interest
--   • 500 Minors & Youth (Ages 0 to 17, i = 1..500):
--       - 0-2 Infants & Toddlers (90): Delivery attendants, NPC birth registration, breastfeeding, childhood vaccines
--       - 2-5 Nursery Class (120): Enrolled in early childhood development, NURSERY_1, NURSERY_2, NURSERY_3 profiles & results
--       - 6-11 Primary School (160): PRIMARY_1 to PRIMARY_6, feeding program, literacy/numeracy scores, FSLC exams
--       - 12-17 Secondary School In-Session (70): JSS1 to SSS3, WAEC/NECO registrations, exam fee subsidy
--       - 14-17 Teen Vocational Apprentices (35): Artisans & craft apprenticeships in citizen_profile.child_vocational_trades
--       - 12-17 Out-of-School Youth (25): Non-enrolled minors helping in domestic trade or agriculture
--
-- Default login password for all seeded citizens: Password123!
-- ============================================================================

DO $$
DECLARE
    -- BCrypt password hash (cost 12) for 'Password123!'
    v_hashed_pw TEXT := auth.crypt('Password123!', auth.gen_salt('bf', 12));
    v_max_id BIGINT := COALESCE((SELECT MAX(id) FROM auth.users_auth), 0);
    v_offset BIGINT := v_max_id + 10000;
    v_officer_code VARCHAR(30) := (SELECT citizen_code FROM auth.admin_user LIMIT 1);

    -- Authentic Nigerian names representing major geopolitical zones
    v_male_first TEXT[] := ARRAY[
        'Damilola', 'Tobi', 'Somto', 'Chima', 'Kabir', 'Mustapha', 'Usman', 'Bamidele',
        'Jide', 'Chisom', 'Eloghosa', 'Osaro', 'Emeka', 'Godwin', 'Kazeem', 'Ahmed',
        'Olawale', 'Kalu', 'Tamuno', 'Aliyu', 'Ayomide', 'Ifeanyi', 'Oladipo', 'Gbolahan',
        'Chukwudi', 'Tunde', 'Adebayo', 'Ibrahim', 'Musa', 'Sani', 'Uche', 'Osaze',
        'Efe', 'Chinedu', 'Kelechi', 'Babatunde', 'Femi', 'Yakubu', 'Abdullahi', 'Nnamdi'
    ];
    v_female_first TEXT[] := ARRAY[
        'Yetunde', 'Amara', 'Bilkisu', 'Folashade', 'Omolara', 'Anwuli', 'Isoken', 'Osas',
        'Nneoma', 'Habiba', 'Safiya', 'Simisola', 'Opeyemi', 'Chinwe', 'Dabira', 'Khadijah',
        'Eniola', 'Chisom', 'Fadekemi', 'Olamide', 'Adanna', 'Blessing', 'Bukola', 'Asma''u',
        'Chidera', 'Ngozi', 'Amina', 'Zainab', 'Funke', 'Bisi', 'Eseosa', 'Ivie',
        'Adaeze', 'Fatima', 'Hauwa', 'Tolu', 'Yemi', 'Nneka', 'Chioma', 'Aisha'
    ];
    v_last_names TEXT[] := ARRAY[
        'Alabi', 'Momoh', 'Afolabi', 'Shehu', 'Adeoti', 'Nwachukwu', 'Maduka', 'Giwa',
        'Sanusi', 'Bello', 'Ehigiator', 'Omoruyi', 'Anyanwu', 'Adekunle', 'Balarabe', 'Kyari',
        'Soyinka', 'Ekwueme', 'Okorie', 'Dosunmu', 'Agbaje', 'Uba', 'Falana', 'Bankole',
        'Okafor', 'Adeyemi', 'Ibrahim', 'Obasanjo', 'Eze', 'Okonkwo', 'Ojo', 'Mohammed',
        'Suleiman', 'Ighodaro', 'Osagie', 'Nwosu', 'Adewale', 'Danjuma', 'Abubakar', 'Balogun'
    ];
    v_middle_names TEXT[] := ARRAY[
        'Ayodele', 'Chiamaka', 'Babajide', 'Hassan', 'Oluwatobi', 'Nkem', 'Danladi', 'Onyinye',
        'Temitope', 'Zubairu', 'Chisom', 'Omotayo', 'Nnamdi', 'Chukwuemeka', 'Grace', 'Bello',
        'Ade', 'John', 'Mary', 'Olu', 'Isa', 'Daniel', 'Blessing', 'Victoria', NULL, NULL
    ];

    -- States & LGAs matching auth.nigerian_state enum and states_and_lga.json
    v_states auth.nigerian_state[] := ARRAY[
        'Edo'::auth.nigerian_state, 'Lagos'::auth.nigerian_state, 'Kano'::auth.nigerian_state,
        'Rivers'::auth.nigerian_state, 'Oyo'::auth.nigerian_state, 'Anambra'::auth.nigerian_state,
        'Kaduna'::auth.nigerian_state, 'Delta'::auth.nigerian_state, 'Abia'::auth.nigerian_state,
        'FCT'::auth.nigerian_state, 'Plateau'::auth.nigerian_state, 'Akwa Ibom'::auth.nigerian_state
    ];
    v_lgas TEXT[] := ARRAY[
        'Oredo', 'Ikeja', 'Kano Municipal', 'Port Harcourt', 'Ibadan North', 'Awka South',
        'Kaduna North', 'Warri South', 'Aba South', 'Abuja Municipal', 'Jos North', 'Uyo'
    ];
    v_alt_lgas TEXT[] := ARRAY[
        'Ikpoba-Okha', 'Alimosho', 'Fagge', 'Obio/Akpor', 'Akinyele', 'Onitsha North',
        'Chikun', 'Ughelli North', 'Osisioma', 'Bwari', 'Jos South', 'Ikot Ekpene'
    ];

    v_blood_groups TEXT[] := ARRAY['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'];
    v_genotypes TEXT[] := ARRAY['AA', 'AA', 'AA', 'AS', 'AS', 'SS', 'AC'];

    -- Institutions for Tertiary Education
    v_universities TEXT[] := ARRAY[
        'University of Lagos', 'University of Benin', 'University of Nigeria, Nsukka',
        'Ahmadu Bello University', 'University of Ibadan', 'Obafemi Awolowo University',
        'Federal University of Technology, Akure', 'Lagos State University',
        'University of Port Harcourt', 'Yaba College of Technology', 'Auchi Polytechnic',
        'Federal Polytechnic, Ilaro', 'Kaduna Polytechnic', 'Covenant University'
    ];
    v_ug_courses TEXT[] := ARRAY[
        'Software Engineering', 'Biochemistry', 'Civil Engineering', 'Mass Communication',
        'Political Science', 'Nursing Science', 'Economics', 'Estate Management',
        'Microbiology', 'Mechanical Engineering', 'Accounting', 'Dentistry',
        'Pharmacy', 'Architecture', 'Law', 'Electrical Engineering'
    ];
    v_pg_courses TEXT[] := ARRAY[
        'Computer Science (Artificial Intelligence)', 'Master of Business Administration (MBA)',
        'Public Health (Epidemiology)', 'Data Analytics & Big Data', 'Educational Administration',
        'Electrical & Telecommunications Engineering', 'Development Economics',
        'Cyber Security & Information Assurance', 'Environmental Management', 'Medical Microbiology'
    ];

    -- Vocational Trades across adult trainees and minor apprentices
    v_vocational_trades TEXT[] := ARRAY[
        'Solar Inverter & PV Installation', 'Automotive Diagnostic Mechatronics',
        'UI/UX & Web Development', 'Fashion Design & Garment Construction',
        'Commercial Catering & Pastry Baking', 'Aluminum Fabrication & Glazing',
        'CCTV & Biometric Security Systems', 'Tiling & Plaster of Paris Installation',
        'Barbing & Professional Cosmetology', 'Domestic Plumbing & Pipefitting',
        'Welding & Structural Steel Fabrication', 'Refrigeration & Air Conditioning (HVAC)'
    ];
    v_vocational_centers TEXT[] := ARRAY[
        'National Directorate of Employment Center', 'Industrial Training Fund Hub',
        'State Vocational & Technical College', 'Edo Innovation Hub',
        'LASTVEB Vocational Hub', 'Federal Technology Incubation Centre',
        'Master Artisan Apprenticeship Workshop'
    ];

    -- Employers
    v_employers TEXT[] := ARRAY[
        'Apex Financial Holdings Plc', 'Dangote Industries Limited', 'Access Bank Nigeria',
        'Federal Ministry of Communications & Digital Economy', 'Prime Horizon Technologies',
        'Nigerian Breweries Plc', 'Julius Berger Nigeria', 'Flour Mills of Nigeria',
        'United Bank for Africa', 'Zenith Bank Plc', 'BUA Group', 'Lagos State Internal Revenue Service'
    ];

    -- Hospitals, PFAs, and HMOs
    v_hospitals TEXT[] := ARRAY[
        'University of Benin Teaching Hospital', 'Lagos University Teaching Hospital',
        'National Hospital Abuja', 'Aminu Kano Teaching Hospital',
        'University College Hospital, Ibadan', 'General Hospital Ikeja',
        'University of Port Harcourt Teaching Hospital', 'Federal Medical Centre, Asaba'
    ];
    v_pfas TEXT[] := ARRAY[
        'Stanbic IBTC Pension', 'ARM Pension Managers', 'Access Pensions',
        'FCMB Pensions', 'Trustfund Pensions', 'Leadway Pensure PFA',
        'Premium Pension Limited', 'Veritas Glanvills Pensions'
    ];
    v_hmos TEXT[] := ARRAY[
        'Reliance HMO', 'Hygeia HMO', 'AXA Mansard Health',
        'Avon Healthcare', 'Leadway Health', 'Redcare HMO', 'Total Health Trust'
    ];

    -- Nursery Schools
    v_nursery_schools TEXT[] := ARRAY[
        'Sunflower Early Learning Academy', 'Bright Stars Model Nursery School',
        'Graceful Steps Nursery & Primary', 'Crescent Early Childhood Centre',
        'Heritage Tots International School'
    ];

    -- Loop variables
    i INT;
    v_idx BIGINT;
    v_age INT;
    v_dob DATE;
    v_gender auth.gender_type;
    v_first TEXT;
    v_middle TEXT;
    v_last TEXT;
    v_state_idx INT;
    v_res_idx INT;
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
    v_inserted BOOLEAN;
    v_retry INT;

    -- Canonical field values
    v_curr_edu_level TEXT;        -- 'NURSERY', 'PRIMARY', 'SECONDARY', 'TERTIARY', 'NONE'
    v_highest_qual TEXT;          -- 'NONE', 'FSLC', 'SSCE_WAEC', 'SSCE_NECO', 'OND', 'HND', 'BSC', 'MSC', 'PHD', 'PROFESSIONAL_CERT'
    v_post_sec_pathway TEXT;      -- 'UNIVERSITY', 'POLYTECHNIC', 'VOCATIONAL_COLLEGE', 'APPRENTICESHIP', 'NOT_IN_EDUCATION'
    v_pref_career_track TEXT;     -- 'STEM', 'HUMANITIES', 'VOCATIONAL', 'COMMERCIAL', 'ARTS'
    v_sec_enroll_status TEXT;     -- 'JSS1', 'JSS2', 'JSS3', 'SSS1', 'SSS2', 'SSS3', 'OUT_OF_SCHOOL'
    v_emp_status_prog TEXT;       -- 'EMPLOYED', 'SELF_EMPLOYED', 'UNDEREMPLOYED', 'UNEMPLOYED'
    v_emp_status_enum citizen_profile.employment_status_type; -- 'employed', 'unemployed', 'business_owner'
    v_income_range TEXT;          -- 'BELOW_30K', '30K_TO_100K', '100K_TO_250K', '250K_TO_500K', 'ABOVE_500K', 'NO_INCOME'
    v_industry_sec TEXT;          -- 'TECH', 'AGRICULTURE', 'HEALTHCARE', 'EDUCATION', 'PUBLIC_SERVICE', 'FINANCE', 'RETAIL', 'CONSTRUCTION', 'MANUFACTURING', 'CREATIVE', 'OTHER'
    v_marital_prog TEXT;          -- 'SINGLE', 'MARRIED', 'DIVORCED', 'WIDOWED', 'SEPARATED'
    v_marital_family TEXT;        -- 'SINGLE', 'MARRIED', 'DIVORCED', 'WIDOWED'
    v_housing_tenure TEXT;        -- 'RENTING', 'OWNER_WITH_MORTGAGE', 'OWNER_FREE_AND_CLEAR', 'SQUATTING', 'FAMILY_HOME', 'GOVERNMENT_HOUSING'
    v_primary_income TEXT;        -- 'SALARY', 'BUSINESS', 'AGRICULTURE', 'RENTAL_INCOME', 'PENSION', 'DEPENDENT_ON_FAMILY', 'OTHER'
    v_secondary_income TEXT;      -- 'NONE', 'POULTRY', 'RETAIL', 'STOCKS_INVESTMENTS', 'REAL_ESTATE', 'CONSULTANCY', 'OTHER'
    v_retire_plan TEXT;           -- 'CONSULTING', 'FARMING', 'RETAIL_BUSINESS', 'FULL_REST', 'VOLUNTEERING', 'OTHER'
    v_pfa_balance TEXT;           -- 'BELOW_500K', '500K_TO_2M', '2M_TO_10M', 'ABOVE_10M', 'NO_PENSION'
    v_active_aging TEXT;          -- 'SEMI_RETIRED', 'FULLY_RETIRED_INACTIVE', 'VOLUNTEERING', 'STILL_WORKING'
    v_mobility TEXT;              -- 'FULLY_MOBILE', 'NEEDS_SOME_ASSISTANCE', 'WHEELCHAIR_USER'
    v_social_network TEXT;        -- 'FAMILY_CO_RESIDENT', 'COMMUNITY_SUPPORT', 'RELIGIOUS_COMMUNITY', 'ISOLATED_NO_SUPPORT'
    v_pension_disburse TEXT;      -- 'RECEIVING_ON_TIME', 'RECEIVING_DELAYED', 'STOPPED_RECEIVING', 'NO_PENSION'
    v_elderly_living TEXT;        -- 'LIVING_ALONE', 'WITH_FAMILY', 'CARE_HOME', 'COMMUNITY_SHELTER'
    v_adl_level TEXT;             -- 'NONE', 'SOME_ASSISTANCE', 'FULL_ASSISTANCE'
    v_risk_level TEXT;            -- 'LOW_RISK', 'MEDIUM_RISK', 'HIGH_RISK'
    v_delivery_assistant TEXT;    -- 'DOCTOR', 'MIDWIFE', 'TRADITIONAL_ATTENDANT', 'NONE'
    v_fslc_grade_val TEXT;        -- 'DISTINCTION', 'CREDIT', 'MERIT', 'PASS', 'FAIL'

    -- Sub-segmentation flags & values
    v_is_undergrad BOOLEAN;
    v_is_postgrad BOOLEAN;
    v_is_not_in_school BOOLEAN;
    v_is_vocation BOOLEAN;
    v_vocation_trade TEXT;
    v_vocation_center TEXT;
    v_tertiary_type TEXT;         -- 'FEDERAL', 'STATE', 'PRIVATE', 'POLYTECHNIC', 'COLLEGE_OF_EDUCATION', 'MONOTECHNIC'
    v_tertiary_level TEXT;        -- '100_LEVEL', '200_LEVEL', '300_LEVEL', '400_LEVEL', '500_LEVEL', 'ND_1', 'ND_2', 'HND_1', 'HND_2', 'PGD', 'MASTERS', 'PHD'
    v_tertiary_sem TEXT;          -- 'FIRST_SEMESTER', 'SECOND_SEMESTER'
    v_nature_emp TEXT;            -- 'FULL_TIME', 'PART_TIME', 'CONTRACT', 'GIG_FREELANCE'
    v_unemp_step TEXT;            -- 'SEARCH_FOR_JOBS', 'FUNDS_FOR_BUSINESS', 'CONTINUE_WITH_SCHOOL', 'VOCATIONAL_SKILL_ACQUISITION', 'OTHER'
    v_course_name TEXT;
    v_cgpa NUMERIC(4,2);
    v_wives INT;
    v_has_children BOOLEAN;
    v_num_children INT;
    v_is_pregnant BOOLEAN;
    v_has_hmo BOOLEAN;
    v_employer_name TEXT;
    v_has_chronic BOOLEAN;
    v_school_name TEXT;
    v_current_class TEXT;
BEGIN
    -- Collect initial adult NIN pool from DB to serve as parent links for minors
    SELECT ARRAY_AGG(nin) INTO v_adult_nins
    FROM (
        SELECT nin FROM auth.users_auth
        WHERE nin IS NOT NULL AND date_of_birth <= CURRENT_DATE - INTERVAL '25 years'
        LIMIT 300
    ) sub;

    -- ========================================================================
    -- PASS 1: 1,500 ADULTS (Ages 18 to 85, i = 501..2000)
    -- ========================================================================
    FOR i IN 501..2000 LOOP
        v_idx := v_offset + i;

        -- Life stages distribution across adulthood
        IF i <= 850 THEN
            v_age := 18 + (i % 8);         -- 18-25: Young Adults & Undergraduates
        ELSIF i <= 1200 THEN
            v_age := 26 + (i % 9);         -- 26-34: Workforce Entry & Postgraduates
        ELSIF i <= 1550 THEN
            v_age := 35 + (i % 10);        -- 35-44: Career Growth, Enterprise, Family
        ELSIF i <= 1750 THEN
            v_age := 45 + (i % 15);        -- 45-59: Mid-Life & Pre-Retirement
        ELSE
            v_age := 60 + (i % 26);        -- 60-85: Active Aging & Seniors / Pensioners
        END IF;

        v_dob := (CURRENT_DATE - (v_age * INTERVAL '1 year') - ((i * 17 % 360) * INTERVAL '1 day'))::date;
        v_gender := CASE WHEN (i % 2 = 0) THEN 'male'::auth.gender_type ELSE 'female'::auth.gender_type END;

        IF v_gender = 'male' THEN
            v_first := v_male_first[1 + ((i * 7) % array_length(v_male_first, 1))];
        ELSE
            v_first := v_female_first[1 + ((i * 11) % array_length(v_female_first, 1))];
        END IF;
        v_middle := v_middle_names[1 + ((i * 3) % array_length(v_middle_names, 1))];
        v_last := v_last_names[1 + ((i * 5) % array_length(v_last_names, 1))];

        v_state_idx := 1 + ((i * 3) % array_length(v_states, 1));
        v_res_idx := 1 + ((i * 7) % array_length(v_states, 1));
        v_state_orig := v_states[v_state_idx];
        v_state_res := v_states[v_res_idx];
        v_lga_orig := CASE WHEN (i % 2 = 0) THEN v_lgas[v_state_idx] ELSE v_alt_lgas[v_state_idx] END;
        v_lga_res := CASE WHEN (i % 3 = 0) THEN v_alt_lgas[v_res_idx] ELSE v_lgas[v_res_idx] END;

        -- Unique 11-digit adult NIN
        v_nin := LPAD((78000000000::bigint + v_idx)::text, 11, '0');
        v_email := CASE WHEN (i % 14 = 0) THEN NULL ELSE 'citizen.' || v_idx || '@citieye.ng' END;
        v_phone := CASE WHEN (i % 28 = 0) THEN NULL ELSE '080' || LPAD((v_idx % 100000000)::text, 8, '0') END;

        -- Insert auth.users_auth (triggers compute citizen_code and auto-place initial cohort)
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
                    (10 + (i % 190))::text || ' Commercial Avenue, ' || v_lga_res,
                    v_state_res, v_state_orig, v_gender, 'citizen'::auth.user_role
                ) RETURNING citizen_code INTO v_citizen_code;
                v_inserted := TRUE;
            EXCEPTION WHEN unique_violation THEN
                v_retry := v_retry + 1;
            END;
        END LOOP;

        IF v_age BETWEEN 26 AND 55 THEN
            v_adult_nins := array_append(v_adult_nins, v_nin);
        END IF;

        -- --------------------------------------------------------------------
        -- Education Demographics Segmentation
        --   1. Undergraduate (Ages 18-26, ~210 citizens)
        --   2. Postgraduate (Ages 24-45, ~175 citizens)
        --   3. Not In School (~1,115 citizens: terminal FSLC/SSCE/OND/BSC)
        -- --------------------------------------------------------------------
        v_is_undergrad := (v_age BETWEEN 18 AND 26 AND (i % 5 IN (0, 1, 2) AND i <= 850));
        v_is_postgrad := (v_age BETWEEN 24 AND 45 AND NOT v_is_undergrad AND (i % 4 IN (0, 1) AND i BETWEEN 851 AND 1200));
        v_is_not_in_school := NOT v_is_undergrad AND NOT v_is_postgrad;

        -- --------------------------------------------------------------------
        -- Jobs & Business: Vocational Trade Accounted For
        --   Adults undergoing vocational training (~220 citizens)
        -- --------------------------------------------------------------------
        v_is_vocation := (v_age BETWEEN 18 AND 45 AND NOT v_is_undergrad AND NOT v_is_postgrad AND (i % 4 = 2));
        v_vocation_trade := CASE WHEN v_is_vocation THEN v_vocational_trades[1 + (i % array_length(v_vocational_trades, 1))] ELSE NULL END;
        v_vocation_center := CASE WHEN v_is_vocation THEN v_vocational_centers[1 + (i % array_length(v_vocational_centers, 1))] ELSE NULL END;

        -- Canonical educational fields
        IF v_is_undergrad THEN
            v_curr_edu_level := 'TERTIARY';
            v_highest_qual := CASE (i % 3) WHEN 0 THEN 'SSCE_WAEC' WHEN 1 THEN 'SSCE_NECO' ELSE 'OND' END;
            v_post_sec_pathway := CASE WHEN (i % 4 = 0) THEN 'POLYTECHNIC' ELSE 'UNIVERSITY' END;
            v_tertiary_level := (ARRAY['100_LEVEL', '200_LEVEL', '300_LEVEL', '400_LEVEL', '500_LEVEL', 'ND_1', 'ND_2', 'HND_1', 'HND_2'])[1 + (i % 9)];
            v_tertiary_type := CASE WHEN v_tertiary_level LIKE '%ND%' THEN 'POLYTECHNIC' ELSE (CASE WHEN i % 3 = 0 THEN 'STATE' ELSE 'FEDERAL' END) END;
            v_course_name := v_ug_courses[1 + (i % array_length(v_ug_courses, 1))];
            v_cgpa := ROUND((2.60 + ((i % 23) * 0.10))::numeric, 2);
        ELSIF v_is_postgrad THEN
            v_curr_edu_level := 'TERTIARY';
            v_highest_qual := CASE (i % 3) WHEN 0 THEN 'BSC' WHEN 1 THEN 'HND' ELSE 'MSC' END;
            v_post_sec_pathway := 'UNIVERSITY';
            v_tertiary_level := (ARRAY['PGD', 'MASTERS', 'PHD'])[1 + (i % 3)];
            v_tertiary_type := CASE WHEN (i % 4 = 0) THEN 'STATE' ELSE 'FEDERAL' END;
            v_course_name := v_pg_courses[1 + (i % array_length(v_pg_courses, 1))];
            v_cgpa := ROUND((3.70 + ((i % 12) * 0.10))::numeric, 2);
        ELSIF v_is_vocation THEN
            v_curr_edu_level := 'SECONDARY';
            v_highest_qual := 'PROFESSIONAL_CERT';
            v_post_sec_pathway := 'VOCATIONAL_COLLEGE';
            v_tertiary_level := NULL;
            v_tertiary_type := NULL;
            v_course_name := NULL;
            v_cgpa := NULL;
        ELSIF v_age >= 55 AND (i % 3 = 0) THEN
            v_curr_edu_level := 'PRIMARY';
            v_highest_qual := 'FSLC';
            v_post_sec_pathway := 'NOT_IN_EDUCATION';
            v_tertiary_level := NULL;
            v_tertiary_type := NULL;
            v_course_name := NULL;
            v_cgpa := NULL;
        ELSE
            v_curr_edu_level := 'SECONDARY';
            v_highest_qual := CASE (i % 5) WHEN 0 THEN 'SSCE_WAEC' WHEN 1 THEN 'OND' WHEN 2 THEN 'HND' WHEN 3 THEN 'BSC' ELSE 'FSLC' END;
            v_post_sec_pathway := 'NOT_IN_EDUCATION';
            v_tertiary_level := NULL;
            v_tertiary_type := NULL;
            v_course_name := NULL;
            v_cgpa := NULL;
        END IF;

        v_pref_career_track := (ARRAY['STEM', 'HUMANITIES', 'VOCATIONAL', 'COMMERCIAL', 'ARTS'])[1 + (i % 5)];

        -- --------------------------------------------------------------------
        -- Canonical Employment & Business Status
        -- --------------------------------------------------------------------
        IF v_age >= 60 THEN
            v_emp_status_prog := 'UNEMPLOYED';
            v_emp_status_enum := 'unemployed'::citizen_profile.employment_status_type;
            v_income_range := (ARRAY['BELOW_30K', '30K_TO_100K', '100K_TO_250K', '250K_TO_500K', 'NO_INCOME'])[1 + (i % 5)];
            v_primary_income := 'PENSION';
            v_employer_name := NULL;
        ELSIF v_is_vocation THEN
            v_emp_status_prog := 'UNDEREMPLOYED';
            v_emp_status_enum := 'unemployed'::citizen_profile.employment_status_type;
            v_income_range := 'BELOW_30K';
            v_primary_income := 'DEPENDENT_ON_FAMILY';
            v_employer_name := NULL;
        ELSIF v_is_undergrad THEN
            v_emp_status_prog := 'UNEMPLOYED';
            v_emp_status_enum := 'unemployed'::citizen_profile.employment_status_type;
            v_income_range := (ARRAY['NO_INCOME', 'BELOW_30K'])[1 + (i % 2)];
            v_primary_income := 'DEPENDENT_ON_FAMILY';
            v_employer_name := NULL;
        ELSIF (i % 3 = 0) THEN
            -- Formally Employed
            v_emp_status_prog := 'EMPLOYED';
            v_emp_status_enum := 'employed'::citizen_profile.employment_status_type;
            v_income_range := (ARRAY['30K_TO_100K', '100K_TO_250K', '250K_TO_500K', 'ABOVE_500K'])[1 + (i % 4)];
            v_primary_income := 'SALARY';
            v_employer_name := v_employers[1 + (i % array_length(v_employers, 1))];
        ELSIF (i % 3 = 1) THEN
            -- Business Owner
            v_emp_status_prog := 'SELF_EMPLOYED';
            v_emp_status_enum := 'business_owner'::citizen_profile.employment_status_type;
            v_income_range := (ARRAY['30K_TO_100K', '100K_TO_250K', '250K_TO_500K', 'ABOVE_500K'])[1 + (i % 4)];
            v_primary_income := 'BUSINESS';
            v_employer_name := v_last || ' Integrated Enterprises';
        ELSE
            -- Unemployed
            v_emp_status_prog := 'UNEMPLOYED';
            v_emp_status_enum := 'unemployed'::citizen_profile.employment_status_type;
            v_income_range := 'NO_INCOME';
            v_primary_income := 'DEPENDENT_ON_FAMILY';
            v_employer_name := NULL;
        END IF;

        v_industry_sec := (ARRAY['TECH', 'AGRICULTURE', 'HEALTHCARE', 'EDUCATION', 'PUBLIC_SERVICE', 'FINANCE', 'RETAIL', 'CONSTRUCTION', 'MANUFACTURING', 'CREATIVE', 'OTHER'])[1 + (i % 11)];
        v_housing_tenure := (ARRAY['RENTING', 'OWNER_WITH_MORTGAGE', 'OWNER_FREE_AND_CLEAR', 'SQUATTING', 'FAMILY_HOME', 'GOVERNMENT_HOUSING'])[1 + (i % 6)];
        v_risk_level := (ARRAY['LOW_RISK', 'MEDIUM_RISK', 'HIGH_RISK'])[1 + (i % 3)];
        v_secondary_income := (ARRAY['NONE', 'POULTRY', 'RETAIL', 'STOCKS_INVESTMENTS', 'REAL_ESTATE', 'CONSULTANCY', 'OTHER'])[1 + (i % 7)];
        v_retire_plan := (ARRAY['CONSULTING', 'FARMING', 'RETAIL_BUSINESS', 'FULL_REST', 'VOLUNTEERING', 'OTHER'])[1 + (i % 6)];
        v_pfa_balance := (ARRAY['BELOW_500K', '500K_TO_2M', '2M_TO_10M', 'ABOVE_10M', 'NO_PENSION'])[1 + (i % 5)];
        v_active_aging := (ARRAY['SEMI_RETIRED', 'FULLY_RETIRED_INACTIVE', 'VOLUNTEERING', 'STILL_WORKING'])[1 + (i % 4)];
        v_mobility := (ARRAY['FULLY_MOBILE', 'NEEDS_SOME_ASSISTANCE', 'WHEELCHAIR_USER'])[1 + (i % 3)];
        v_social_network := (ARRAY['FAMILY_CO_RESIDENT', 'COMMUNITY_SUPPORT', 'RELIGIOUS_COMMUNITY', 'ISOLATED_NO_SUPPORT'])[1 + (i % 4)];
        v_pension_disburse := (ARRAY['RECEIVING_ON_TIME', 'RECEIVING_DELAYED', 'STOPPED_RECEIVING', 'NO_PENSION'])[1 + (i % 4)];
        v_elderly_living := (ARRAY['LIVING_ALONE', 'WITH_FAMILY', 'CARE_HOME', 'COMMUNITY_SHELTER'])[1 + (i % 4)];
        v_adl_level := (ARRAY['NONE', 'SOME_ASSISTANCE', 'FULL_ASSISTANCE'])[1 + (i % 3)];

        -- Maternal Health / Pregnancy (Ages 18-45)
        v_is_pregnant := (v_gender = 'female' AND v_age BETWEEN 18 AND 45 AND (i % 3 = 0));
        v_has_hmo := (i % 3 != 0);
        v_has_chronic := (v_age >= 50 AND (i % 3 = 0));

        -- Family & Marital Status
        IF v_age < 23 THEN
            v_marital_prog := 'SINGLE';
            v_marital_family := 'SINGLE';
            v_wives := NULL;
            v_has_children := FALSE;
            v_num_children := 0;
        ELSIF v_age >= 65 AND (i % 3 = 0) THEN
            v_marital_prog := 'WIDOWED';
            v_marital_family := 'WIDOWED';
            v_wives := NULL;
            v_has_children := TRUE;
            v_num_children := 2 + (i % 4);
        ELSIF (i % 6 = 4) THEN
            v_marital_prog := 'DIVORCED';
            v_marital_family := 'DIVORCED';
            v_wives := NULL;
            v_has_children := (i % 2 = 0);
            v_num_children := CASE WHEN v_has_children THEN 1 + (i % 3) ELSE 0 END;
        ELSE
            v_marital_prog := 'MARRIED';
            v_marital_family := 'MARRIED';
            v_wives := CASE WHEN v_gender = 'male' THEN (CASE WHEN i % 7 = 0 THEN 2 + (i % 2) ELSE 1 END) ELSE NULL END;
            v_has_children := TRUE;
            v_num_children := 1 + (i % 5);
        END IF;

        -- --------------------------------------------------------------------
        -- Insert citizen_profile.profiles with Valid Canonical Values
        -- --------------------------------------------------------------------
        INSERT INTO citizen_profile.profiles (
            citizen_code, lga, hometown,
            current_educational_level, highest_educational_qualification, course_of_study,
            age, university_attended, degree_attained, year_of_graduation,
            is_expectant_parent, household_size, is_pregnant,
            blood_group, blood_genotype, current_employment_status,
            place_of_employment_business, name_of_employer_business, nature_of_business_job,
            -- Cohort 19-26 Higher Education
            post_sec_pathway, tertiary_institution_name, tertiary_institution_code,
            nelfund_student_loan, cgpa, expected_graduation_year,
            nysc_callup_number, nysc_posting_state, vocational_licensing,
            -- Cohort 27-32 Workforce Entry
            employment_status, highest_academic_qualification, tin_number, bvn_number,
            monthly_income_range, nhis_enrolled, industry_sector, business_registration_number,
            -- Cohort 33-41 Career Growth & Family
            marital_status, dependent_children_count, housing_tenure_status,
            nhf_contributor, cps_pension_pin,
            -- Cohort 42-44 Mid-Life Reinvention
            reskilling_interest, physical_obsolescence_risk, primary_income_source,
            business_expansion_capital, cardio_screening_date,
            -- Cohort 45-48 Consolidation
            estate_plan_will_registered, land_title_number, secondary_income_sector,
            -- Cohort 49-54 Pre-Retirement
            expected_retirement_age, years_of_service, retirement_livelihood_plan,
            pfa_pension_balance_range, annual_geriatric_checkup,
            -- Cohort 55-60 Active Aging
            active_aging_status, mobility_level, social_support_network,
            -- Cohort 61+ Senior Elders
            pension_disbursement_status, elderly_living_arrangement, adl_assistance_level,
            -- Health & Chronic Conditions
            hypertension_diabetes_flag, chronic_health_registry,
            -- Foundational/General Class Grade if tertiary
            current_class_grade,
            updated_at
        ) VALUES (
            v_citizen_code, v_lga_orig, v_lga_orig || ' Ward ' || (1 + i % 5),
            v_curr_edu_level, v_highest_qual,
            v_course_name,
            v_age,
            CASE WHEN v_is_undergrad OR v_is_postgrad THEN v_universities[1 + (i % array_length(v_universities, 1))] ELSE NULL END,
            CASE WHEN v_is_postgrad THEN 'BSC' ELSE NULL END,
            CASE WHEN v_is_postgrad THEN (EXTRACT(YEAR FROM CURRENT_DATE)::int - (2 + i % 6)) ELSE NULL END,
            v_is_pregnant OR (v_gender = 'male' AND v_has_children AND i % 7 = 0),
            1 + v_num_children + (CASE WHEN v_wives IS NOT NULL THEN v_wives ELSE 0 END),
            v_is_pregnant,
            v_blood_groups[1 + (i % array_length(v_blood_groups, 1))],
            v_genotypes[1 + (i % array_length(v_genotypes, 1))],
            v_emp_status_enum,
            v_lga_res,
            v_employer_name,
            v_industry_sec,
            -- Cohort 19-26
            v_post_sec_pathway,
            CASE WHEN v_is_undergrad OR v_is_postgrad THEN v_universities[1 + (i % array_length(v_universities, 1))] ELSE NULL END,
            CASE WHEN v_is_undergrad OR v_is_postgrad THEN 'UNI-' || LPAD((i % 100)::text, 3, '0') ELSE NULL END,
            (v_is_undergrad AND i % 3 = 0),
            v_cgpa,
            CASE WHEN v_is_undergrad THEN (EXTRACT(YEAR FROM CURRENT_DATE)::int + (1 + i % 4)) ELSE NULL END,
            CASE WHEN v_age BETWEEN 22 AND 28 THEN 'NYSC/2026/FCT/' || LPAD(i::text, 4, '0') ELSE NULL END,
            CASE WHEN v_age BETWEEN 22 AND 28 THEN (v_states[1 + (i % array_length(v_states, 1))])::text ELSE NULL END,
            CASE WHEN v_is_vocation THEN 'NABTEB Trade Certified' ELSE NULL END,
            -- Cohort 27-32
            v_emp_status_prog, v_highest_qual,
            'TIN' || LPAD((v_idx % 10000000)::text, 7, '0'),
            LPAD((55000000000::bigint + v_idx)::text, 11, '0'),
            v_income_range, v_has_hmo, v_industry_sec,
            CASE WHEN v_emp_status_enum = 'business_owner' THEN (CASE WHEN i % 2 = 0 THEN 'BN-' || (700000 + v_idx) ELSE NULL END) ELSE NULL END,
            -- Cohort 33-41
            v_marital_prog, v_num_children, v_housing_tenure,
            (v_emp_status_enum = 'employed' AND i % 2 = 0),
            CASE WHEN v_age >= 28 AND v_emp_status_enum = 'employed' THEN 'PEN' || LPAD(v_idx::text, 12, '0') ELSE NULL END,
            -- Cohort 42-44
            (v_age BETWEEN 40 AND 55 AND i % 2 = 0), v_risk_level, v_primary_income,
            (v_emp_status_enum = 'business_owner' AND i % 2 = 0),
            CASE WHEN v_age >= 40 THEN (CURRENT_DATE - ((i % 120) * INTERVAL '1 day'))::date ELSE NULL END,
            -- Cohort 45-48
            (v_age >= 45 AND i % 3 = 0),
            CASE WHEN v_age >= 45 AND i % 3 = 0 THEN 'COFO-' || v_idx ELSE NULL END,
            v_secondary_income,
            -- Cohort 49-54
            CASE WHEN v_age >= 49 THEN 60 + (i % 6) ELSE NULL END,
            CASE WHEN v_age >= 49 THEN 15 + (i % 25) ELSE NULL END,
            v_retire_plan, v_pfa_balance,
            CASE WHEN v_age >= 50 THEN (CURRENT_DATE - ((i % 180) * INTERVAL '1 day'))::date ELSE NULL END,
            -- Cohort 55-60
            v_active_aging, v_mobility, v_social_network,
            -- Cohort 61+
            v_pension_disburse, v_elderly_living, v_adl_level,
            -- Health Flags
            v_has_chronic,
            CASE WHEN v_has_chronic THEN 'Hypertension & Type 2 Diabetes' ELSE NULL END,
            v_tertiary_level,
            CURRENT_TIMESTAMP
        );

        -- --------------------------------------------------------------------
        -- Tertiary Education Enrollment (Undergraduate vs Postgraduate)
        -- --------------------------------------------------------------------
        IF v_is_undergrad THEN
            v_tertiary_sem := CASE WHEN (i % 2 = 0) THEN 'FIRST_SEMESTER' ELSE 'SECOND_SEMESTER' END;

            INSERT INTO education.adult_tertiary_profiles (
                citizen_code, institution_name, institution_type, course_of_study,
                duration_of_course_years, current_level, current_semester, academic_session
            ) VALUES (
                v_citizen_code,
                v_universities[1 + (i % array_length(v_universities, 1))],
                v_tertiary_type, v_course_name,
                CASE WHEN v_tertiary_level LIKE '%ND%' THEN 2 ELSE 4 END,
                v_tertiary_level, v_tertiary_sem, '2025/2026'
            );

            INSERT INTO education.adult_tertiary_results (
                citizen_code, academic_session, academic_level, semester, gpa,
                result_document_url, date_of_issuance, notes
            ) VALUES (
                v_citizen_code,
                '2024/2025', v_tertiary_level, 'FIRST_SEMESTER', v_cgpa,
                'https://storage.citieye.ng/results/ug/' || v_citizen_code || '.pdf',
                CURRENT_DATE - INTERVAL '120 days',
                'Verified undergraduate semester statement of results'
            );

        ELSIF v_is_postgrad THEN
            v_tertiary_sem := 'FIRST_SEMESTER';

            INSERT INTO education.adult_tertiary_profiles (
                citizen_code, institution_name, institution_type, course_of_study,
                duration_of_course_years, current_level, current_semester, academic_session
            ) VALUES (
                v_citizen_code,
                v_universities[1 + (i % array_length(v_universities, 1))],
                v_tertiary_type, v_course_name,
                CASE v_tertiary_level WHEN 'PGD' THEN 1 WHEN 'MASTERS' THEN 2 ELSE 3 END,
                v_tertiary_level, v_tertiary_sem, '2025/2026'
            );

            INSERT INTO education.adult_tertiary_results (
                citizen_code, academic_session, academic_level, semester, gpa,
                result_document_url, date_of_issuance, notes
            ) VALUES (
                v_citizen_code,
                '2024/2025', v_tertiary_level, 'FIRST_SEMESTER', v_cgpa,
                'https://storage.citieye.ng/results/pg/' || v_citizen_code || '.pdf',
                CURRENT_DATE - INTERVAL '90 days',
                'Verified postgraduate coursework and thesis research progress'
            );
        END IF;

        -- --------------------------------------------------------------------
        -- Adult Economic Profile
        -- Note: Conforms to V34 (is_unemployed is omitted)
        -- --------------------------------------------------------------------
        v_nature_emp := (ARRAY['FULL_TIME', 'PART_TIME', 'CONTRACT', 'GIG_FREELANCE'])[1 + (i % 4)];
        v_unemp_step := (ARRAY['SEARCH_FOR_JOBS', 'FUNDS_FOR_BUSINESS', 'CONTINUE_WITH_SCHOOL', 'VOCATIONAL_SKILL_ACQUISITION', 'OTHER'])[1 + (i % 5)];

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
            -- Vocational Trade
            v_is_vocation,
            v_vocation_trade,
            v_vocation_center,
            CASE WHEN v_is_vocation THEN v_lga_res || ', ' || v_state_res::text ELSE NULL END,
            CASE WHEN v_is_vocation THEN (ARRAY[3, 6, 9, 12, 18])[1 + (i % 5)] ELSE NULL END,

            -- Business
            (v_emp_status_prog = 'SELF_EMPLOYED'),
            CASE WHEN v_emp_status_prog = 'SELF_EMPLOYED' THEN v_last || ' Integrated Enterprises' ELSE NULL END,
            CASE WHEN v_emp_status_prog = 'SELF_EMPLOYED' THEN v_industry_sec ELSE NULL END,
            (v_emp_status_prog = 'SELF_EMPLOYED' AND i % 2 = 0),
            CASE WHEN v_emp_status_prog = 'SELF_EMPLOYED' AND i % 2 = 0 THEN 'BN-' || (700000 + v_idx) ELSE NULL END,

            -- Employed
            (v_emp_status_prog = 'EMPLOYED'),
            v_employer_name,
            CASE WHEN v_emp_status_prog = 'EMPLOYED' THEN 'Plot ' || (1 + i % 120) || ', Commercial District, ' || v_lga_res ELSE NULL END,
            CASE WHEN v_emp_status_prog = 'EMPLOYED' THEN v_nature_emp ELSE NULL END,

            -- Unemployment Intervention
            CASE WHEN v_emp_status_prog = 'UNEMPLOYED' AND v_age < 60 THEN v_unemp_step ELSE NULL END,
            CASE WHEN v_emp_status_prog = 'UNEMPLOYED' AND v_unemp_step = 'OTHER' THEN 'Micro-grant application pending for agricultural startup equipment' ELSE NULL END,

            -- Pension & Senior Care Home
            (v_age >= 60),
            CASE WHEN v_age >= 50 THEN v_pfas[1 + (i % array_length(v_pfas, 1))] ELSE NULL END,
            (v_age >= 60 AND i % 3 = 0),

            -- Medical HMO
            v_has_hmo,
            CASE WHEN v_has_hmo THEN v_hmos[1 + (i % array_length(v_hmos, 1))] ELSE NULL END,
            CASE WHEN v_has_hmo THEN 'HMO-POL-' || v_idx ELSE NULL END
        );

        -- --------------------------------------------------------------------
        -- Adult Family Profile
        -- --------------------------------------------------------------------
        INSERT INTO citizen_profile.adult_family_profiles (
            citizen_code, gender, marital_status, number_of_wives, has_children, number_of_children
        ) VALUES (
            v_citizen_code, UPPER(v_gender::text), v_marital_family, v_wives, v_has_children, v_num_children
        );

        -- --------------------------------------------------------------------
        -- Maternal Health Profile (Female, ages 18-45)
        -- --------------------------------------------------------------------
        IF v_gender = 'female' AND v_age BETWEEN 18 AND 45 THEN
            INSERT INTO health.maternal_health_profiles (
                citizen_code, is_pregnant, has_started_antenatal, antenatal_hospital_name,
                estimated_due_date, trimester, high_risk_pregnancy_flag, anc_visits_count, notes
            ) VALUES (
                v_citizen_code,
                v_is_pregnant,
                CASE WHEN v_is_pregnant THEN (i % 5 != 0) ELSE FALSE END,
                CASE WHEN v_is_pregnant AND (i % 5 != 0) THEN v_hospitals[1 + (i % array_length(v_hospitals, 1))] ELSE NULL END,
                CASE WHEN v_is_pregnant THEN (CURRENT_DATE + ((20 + (i % 220)) * INTERVAL '1 day'))::date ELSE NULL END,
                CASE WHEN v_is_pregnant THEN 1 + (i % 3) ELSE NULL END,
                (v_is_pregnant AND i % 6 = 0),
                CASE WHEN v_is_pregnant AND (i % 5 != 0) THEN 1 + (i % 7) ELSE 0 END,
                CASE WHEN v_is_pregnant THEN 'Active gestational monitoring & routine ultrasound' ELSE 'Not currently pregnant' END
            );
        END IF;
    END LOOP;

    -- ========================================================================
    -- PASS 2: 500 MINORS & YOUTH (Ages 0 to 17, i = 1..500)
    -- ========================================================================
    FOR i IN 1..500 LOOP
        v_idx := v_offset + i;

        -- Life stages distribution across minor cohorts:
        --   • i IN 1..90: Ages 0-2 (Infants & Toddlers)
        --   • i IN 91..210: Ages 2-5 (NURSERY CLASS)
        --   • i IN 211..370: Ages 6-11 (PRIMARY SCHOOL)
        --   • i IN 371..440: Ages 12-17 (SECONDARY IN-SESSION)
        --   • i IN 441..475: Ages 14-17 (TEEN VOCATIONAL APPRENTICES)
        --   • i IN 476..500: Ages 12-17 (OUT-OF-SCHOOL YOUTH)
        IF i <= 90 THEN
            v_age := i % 3;                -- 0-2 Infants
        ELSIF i <= 210 THEN
            v_age := 2 + (i % 4);          -- 2-5 Nursery Class
        ELSIF i <= 370 THEN
            v_age := 6 + (i % 6);          -- 6-11 Primary School
        ELSIF i <= 440 THEN
            v_age := 12 + (i % 6);         -- 12-17 Secondary In-Session
        ELSIF i <= 475 THEN
            v_age := 14 + (i % 4);         -- 14-17 Teen Vocational Apprentices
        ELSE
            v_age := 12 + (i % 6);         -- 12-17 Out-of-School Youth
        END IF;

        v_dob := (CURRENT_DATE - (v_age * INTERVAL '1 year') - ((i * 13 % 350) * INTERVAL '1 day'))::date;
        v_gender := CASE WHEN (i % 2 = 0) THEN 'male'::auth.gender_type ELSE 'female'::auth.gender_type END;

        IF v_gender = 'male' THEN
            v_first := v_male_first[1 + ((i * 3) % array_length(v_male_first, 1))];
        ELSE
            v_first := v_female_first[1 + ((i * 5) % array_length(v_female_first, 1))];
        END IF;
        v_middle := v_middle_names[1 + ((i * 2) % array_length(v_middle_names, 1))];
        v_last := v_last_names[1 + ((i * 7) % array_length(v_last_names, 1))];

        v_state_idx := 1 + (i % array_length(v_states, 1));
        v_res_idx := 1 + ((i * 2) % array_length(v_states, 1));
        v_state_orig := v_states[v_state_idx];
        v_state_res := v_states[v_res_idx];
        v_lga_orig := v_lgas[v_state_idx];
        v_lga_res := v_alt_lgas[v_res_idx];

        v_parent_nin := v_adult_nins[1 + (i % array_length(v_adult_nins, 1))];

        -- Personal NIN for older adolescents (16-17) or NULL relying on parent NIN
        IF v_age >= 16 AND (i % 2 = 0) THEN
            v_nin := LPAD((78000000000::bigint + v_idx)::text, 11, '0');
        ELSE
            v_nin := NULL;
        END IF;

        v_email := CASE WHEN v_age >= 14 AND (i % 4 = 0) THEN 'minor.' || v_idx || '@citieye.ng' ELSE NULL END;
        v_phone := CASE WHEN v_age >= 15 AND (i % 3 = 0) THEN '081' || LPAD((v_idx % 100000000)::text, 8, '0') ELSE NULL END;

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
                    (5 + (i % 95))::text || ' Heritage Lane, ' || v_lga_res,
                    v_state_res, v_state_orig, v_gender, 'citizen'::auth.user_role
                ) RETURNING citizen_code INTO v_citizen_code;
                v_inserted := TRUE;
            EXCEPTION WHEN unique_violation THEN
                v_retry := v_retry + 1;
            END;
        END LOOP;

        v_is_vocation := (i BETWEEN 441 AND 475);
        v_vocation_trade := CASE WHEN v_is_vocation THEN v_vocational_trades[1 + (i % array_length(v_vocational_trades, 1))] ELSE NULL END;
        v_delivery_assistant := (ARRAY['DOCTOR', 'MIDWIFE', 'TRADITIONAL_ATTENDANT', 'NONE'])[1 + (i % 4)];
        v_fslc_grade_val := (ARRAY['DISTINCTION', 'CREDIT', 'MERIT', 'PASS', 'FAIL'])[1 + (i % 5)];

        -- Determine educational level, class grade, and school name
        IF i <= 90 THEN
            -- 0-2 Infant/Toddler
            v_curr_edu_level := 'NONE';
            v_current_class := NULL;
            v_school_name := NULL;
            v_sec_enroll_status := NULL;
        ELSIF i <= 210 THEN
            -- 2-5 Nursery Class
            v_curr_edu_level := 'NURSERY';
            v_current_class := 'NURSERY_' || (1 + ((i - 91) % 3)); -- NURSERY_1, NURSERY_2, NURSERY_3
            v_school_name := v_nursery_schools[1 + (i % array_length(v_nursery_schools, 1))];
            v_sec_enroll_status := NULL;
        ELSIF i <= 370 THEN
            -- 6-11 Primary School
            v_curr_edu_level := 'PRIMARY';
            v_current_class := 'PRIMARY_' || (1 + (v_age - 6));
            v_school_name := v_lga_res || ' Model Primary School';
            v_sec_enroll_status := NULL;
        ELSIF i <= 440 THEN
            -- 12-17 Secondary School In-Session
            v_curr_edu_level := 'SECONDARY';
            v_sec_enroll_status := CASE WHEN v_age <= 14 THEN 'JSS' || (1 + (v_age - 12)) ELSE 'SSS' || (1 + (v_age - 15)) END;
            v_current_class := v_sec_enroll_status;
            v_school_name := v_lga_res || ' Community Secondary School';
        ELSIF i <= 475 THEN
            -- 14-17 Teen Vocational Apprenticeship (Not in school)
            v_curr_edu_level := 'SECONDARY';
            v_sec_enroll_status := 'OUT_OF_SCHOOL';
            v_current_class := NULL;
            v_school_name := NULL;
        ELSE
            -- 12-17 Out-of-School Youth
            v_curr_edu_level := 'PRIMARY';
            v_sec_enroll_status := 'OUT_OF_SCHOOL';
            v_current_class := NULL;
            v_school_name := NULL;
        END IF;

        -- Insert Minor Progressive Profile
        INSERT INTO citizen_profile.profiles (
            citizen_code, lga, hometown, current_educational_level, age,
            blood_group, blood_genotype,
            -- Cohort 0-5 Early Childhood Development
            birth_weight_kg, delivery_assistant_type, exclusive_breastfeeding_months,
            vaccination_record_completed, missing_vaccines, is_registered_birth, parent_guardian_nin, preschool_enrollment,
            -- Cohort 6-11 Foundational Education
            school_name, current_class_grade, finished_primary_6, has_first_school_leaving_cert, fslc_grade,
            school_meals_recipient, literacy_score_percent, numeracy_score_percent, average_attendance_rate,
            -- Cohort 12-18 Secondary Education
            sec_enrollment_status, annual_grade_average, registered_waec, waec_grades,
            digital_literacy_cert, menstrual_kit_requested, school_fee_indigent_status, preferred_career_track,
            updated_at
        ) VALUES (
            v_citizen_code, v_lga_orig, v_lga_orig,
            v_curr_edu_level,
            v_age,
            v_blood_groups[1 + (i % array_length(v_blood_groups, 1))],
            v_genotypes[1 + (i % array_length(v_genotypes, 1))],
            -- 0-5
            CASE WHEN v_age <= 5 THEN ROUND((2.65 + (i % 12) * 0.12)::numeric, 2) ELSE NULL END,
            CASE WHEN v_age <= 5 THEN v_delivery_assistant ELSE NULL END,
            CASE WHEN v_age <= 5 THEN (i % 7) ELSE NULL END,
            CASE WHEN v_age <= 5 THEN (i % 4 != 0) ELSE NULL END,
            CASE WHEN v_age <= 5 AND (i % 4 = 0) THEN 'Pentavalent-3, Yellow Fever' ELSE NULL END,
            CASE WHEN v_age <= 5 THEN (i % 6 != 0) ELSE NULL END,
            v_parent_nin,
            CASE WHEN v_curr_edu_level = 'NURSERY' THEN TRUE WHEN v_age BETWEEN 3 AND 5 THEN (i % 2 = 0) ELSE NULL END,
            -- 6-11 (or Nursery School name / grade)
            COALESCE(v_school_name, CASE WHEN v_age BETWEEN 6 AND 11 THEN v_lga_res || ' Primary School' ELSE NULL END),
            v_current_class,
            CASE WHEN v_age >= 11 THEN TRUE ELSE FALSE END,
            CASE WHEN v_age >= 11 THEN (i % 3 != 0) ELSE FALSE END,
            CASE WHEN v_age >= 11 AND (i % 3 != 0) THEN v_fslc_grade_val ELSE NULL END,
            CASE WHEN v_age BETWEEN 6 AND 11 THEN (i % 2 = 0) ELSE NULL END,
            CASE WHEN v_age BETWEEN 6 AND 11 THEN 55 + (i % 42) ELSE NULL END,
            CASE WHEN v_age BETWEEN 6 AND 11 THEN 50 + (i % 45) ELSE NULL END,
            CASE WHEN v_age BETWEEN 6 AND 11 THEN 70 + (i % 28) ELSE NULL END,
            -- 12-18
            v_sec_enroll_status,
            CASE WHEN v_sec_enroll_status IS NOT NULL AND v_sec_enroll_status != 'OUT_OF_SCHOOL' THEN ROUND((52.0 + (i % 44))::numeric, 2) ELSE NULL END,
            CASE WHEN v_age >= 16 AND v_sec_enroll_status != 'OUT_OF_SCHOOL' THEN (i % 2 = 0) ELSE FALSE END,
            CASE WHEN v_age >= 16 AND v_sec_enroll_status != 'OUT_OF_SCHOOL' AND i % 2 = 0 THEN 'Math: B3, Eng: A1, Chem: B2, Phys: B3' ELSE NULL END,
            (v_age >= 13 AND i % 3 = 0),
            (v_gender = 'female' AND v_age >= 12 AND i % 2 = 0),
            (i % 4 = 0),
            CASE WHEN v_is_vocation THEN 'VOCATIONAL' WHEN v_age >= 12 THEN (ARRAY['STEM', 'HUMANITIES', 'COMMERCIAL'])[1 + (i % 3)] ELSE NULL END,
            CURRENT_TIMESTAMP
        );

        -- Minor In School: Nursery, Primary, or Secondary Academic Profile & Results
        IF v_current_class IS NOT NULL AND v_school_name IS NOT NULL THEN
            INSERT INTO education.child_academic_profiles (
                citizen_code, school_name, enrollment_date, current_class,
                current_term, academic_session, school_state, school_lga
            ) VALUES (
                v_citizen_code,
                v_school_name,
                (CURRENT_DATE - (GREATEST(1, v_age - 2) * INTERVAL '1 year'))::date,
                v_current_class,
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
                v_current_class,
                1,
                ROUND((62.0 + (i % 35))::numeric, 2),
                'https://storage.citieye.ng/results/child/' || v_citizen_code || '.pdf',
                CURRENT_DATE - INTERVAL '40 days',
                CASE WHEN v_curr_edu_level = 'NURSERY' THEN 'Early childhood developmental assessment & foundational learning progress'
                     ELSE 'End of term verified academic assessment' END
            );
        END IF;

        -- Minor In Vocational Apprenticeship (Jobs & Business domain)
        IF v_is_vocation THEN
            INSERT INTO citizen_profile.child_vocational_trades (
                citizen_code, trade_type, training_center_or_master_name,
                center_address, registration_date, duration_in_months
            ) VALUES (
                v_citizen_code,
                v_vocation_trade,
                'Master ' || v_last || ' Artisan Apprenticeship Workshop',
                'Shop ' || (5 + i % 50) || ', Artisans Complex, ' || v_lga_res,
                (CURRENT_DATE - ((30 + (i % 180)) * INTERVAL '1 day'))::date,
                18
            );
        END IF;

        -- Pediatric Immunizations & Clinic Encounters (Ages 0 to 11)
        IF v_age <= 11 THEN
            INSERT INTO health.child_immunizations (
                citizen_code, vaccine_name, date_administered, facility_name, batch_number
            ) VALUES (
                v_citizen_code,
                (ARRAY['BCG', 'OPV-0', 'OPV-2', 'Pentavalent-3', 'Measles-1', 'Yellow Fever', 'PCV-2'])[1 + (i % 7)],
                (CURRENT_DATE - ((20 + i % 200) * INTERVAL '1 day'))::date,
                v_hospitals[1 + (i % array_length(v_hospitals, 1))],
                'NG-VAX-' || (5000 + i)
            );

            IF i % 3 = 0 THEN
                INSERT INTO health.child_clinical_encounters (
                    citizen_code, hospital_name, visit_date, ailment, treatment_notes
                ) VALUES (
                    v_citizen_code,
                    v_hospitals[1 + (i % array_length(v_hospitals, 1))],
                    (CURRENT_DATE - ((10 + i % 90) * INTERVAL '1 day'))::date,
                    (ARRAY['Fever / Malaria', 'Upper Respiratory Infection', 'Nutritional Assessment', 'Dental Evaluation', 'Routine Wellness Check'])[1 + (i % 5)],
                    'Outpatient consultation and prescription dispensed'
                );
            END IF;
        END IF;

        -- Officer Education Audit Records (sample across minors if officer exists)
        IF v_officer_code IS NOT NULL AND (i % 5 = 0) AND v_school_name IS NOT NULL THEN
            INSERT INTO education.education_records (
                citizen_code, officer_code, record_type, institution_name, academic_year,
                class_grade, subject_grades, attendance_rate
            ) VALUES (
                v_citizen_code, v_officer_code, 'ENROLLMENT',
                v_school_name,
                '2025/2026',
                v_current_class,
                '{"Foundational Literacy": "A", "Numeracy & Logic": "B+"}'::jsonb,
                ROUND((80.0 + (i % 19))::numeric, 2)
            );
        END IF;
    END LOOP;

    RAISE NOTICE 'Successfully seeded 2,000 citizens across all four demographics (1,500 adults + 500 minors).';
END $$;

-- ============================================================================
-- Refresh all analytics materialized views
-- ============================================================================
REFRESH MATERIALIZED VIEW analytics.citizen_summary;
REFRESH MATERIALIZED VIEW analytics.citizen_stats_by_state_lga;
REFRESH MATERIALIZED VIEW analytics.cohort_population;
REFRESH MATERIALIZED VIEW analytics.employment_snapshot;
REFRESH MATERIALIZED VIEW analytics.health_snapshot;

