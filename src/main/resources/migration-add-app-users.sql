-- Run this in Supabase SQL Editor AFTER the main schema.sql
-- This adds the app_users table for Spring Boot's own auth (independent of Supabase Auth)

create table if not exists app_users (
  id           uuid primary key default uuid_generate_v4(),
  email        text unique not null,
  password     text not null,   -- bcrypt hash, never plain text
  name         text not null default '',
  created_at   timestamptz default now()
);

-- RLS: only the service role (Spring Boot via JDBC) can access this table
alter table app_users enable row level security;

-- No public access — Spring Boot connects with the DB password directly
-- so it bypasses RLS via the postgres role
