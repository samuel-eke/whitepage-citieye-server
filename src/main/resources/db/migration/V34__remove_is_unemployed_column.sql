-- Migration: V34__remove_is_unemployed_column.sql
-- Description: Drops redundant is_unemployed column from adult_economic_profiles table

ALTER TABLE citizen_profile.adult_economic_profiles DROP COLUMN IF EXISTS is_unemployed;

