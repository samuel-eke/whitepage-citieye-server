-- Migration: V30__add_parent_nin_index_and_lifecycle_support.sql
-- Optimizes query performance for 1:N parent-to-dependent account lookups and lifecycle queries

CREATE INDEX IF NOT EXISTS idx_users_auth_parent_nin 
    ON auth.users_auth(parent_nin) 
    WHERE parent_nin IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_users_auth_dob 
    ON auth.users_auth(date_of_birth);

